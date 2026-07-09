import base64
import json
import os
from io import BytesIO
from typing import List

import requests
from fastapi import FastAPI, File, Form, UploadFile
from PIL import Image, ImageStat
from pydantic import BaseModel


app = FastAPI(title="MedIA Image AI Service", version="1.1.0")
_xray_model = None
_brain_mri_pipeline = None


class ImageAnalysisResult(BaseModel):
    typeImage: str
    modele: str
    prediction: str
    confiance: float
    observations: List[str]
    recommandation: str


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/predict", response_model=ImageAnalysisResult)
async def predict(
    type_image: str = Form("RADIOGRAPHIE"),
    file: UploadFile = File(...),
):
    content = await file.read()
    content_type = file.content_type or "image/jpeg"

    xray_result = analyze_chest_xray_with_torchxrayvision(content, type_image)
    if xray_result:
        return xray_result

    brain_mri_result = analyze_brain_mri_with_huggingface(content, type_image)
    if brain_mri_result:
        return brain_mri_result

    vision_result = analyze_with_vision_model(content, content_type, type_image)
    if vision_result:
        return vision_result

    return prototype_result(content, type_image)


def analyze_chest_xray_with_torchxrayvision(
    image_bytes: bytes,
    type_image: str,
) -> ImageAnalysisResult | None:
    if type_image.upper() != "RADIOGRAPHIE":
        return None

    try:
        import numpy as np
        import torch
        import torchxrayvision as xrv
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele="torchxrayvision-non-disponible",
            prediction="Modele radiographie thorax non disponible",
            confiance=0,
            observations=[
                "TorchXRayVision, PyTorch ou NumPy n'est pas installe correctement.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Installer torch, torchxrayvision, scikit-image et relancer le service IA.",
        )

    try:
        model = get_xray_model(xrv)
        image = Image.open(BytesIO(image_bytes)).convert("L")
        image_array = np.array(image)
        image_array = xrv.datasets.normalize(image_array, 255)
        image_array = image_array[None, :, :]

        transform = xrv.datasets.XRayCenterCrop()
        image_array = transform(image_array)
        image_array = xrv.datasets.XRayResizer(224)(image_array)

        tensor = torch.from_numpy(image_array).unsqueeze(0).float()
        with torch.no_grad():
            outputs = model(tensor)[0].detach().cpu().numpy()

        scores = {
            pathology: score_to_percent(float(score))
            for pathology, score in zip(model.pathologies, outputs)
        }
        pneumonia_score = scores.get("Pneumonia", 0.0)
        lung_opacity_score = scores.get("Lung Opacity", 0.0)
        support_score = max(pneumonia_score, lung_opacity_score)

        if support_score >= 60:
            prediction = "Suspicion de pneumonie"
            confidence = support_score
        elif support_score >= 40:
            prediction = "Image non concluante: pneumonie possible"
            confidence = support_score
        else:
            prediction = "Normal probable"
            confidence = 100 - support_score

        top_scores = sorted(scores.items(), key=lambda item: item[1], reverse=True)[:5]
        observations = [
            f"{name}: {value:.1f}%"
            for name, value in top_scores
        ]
        observations.append("Modele specialise radiographie thoracique TorchXRayVision.")

        return ImageAnalysisResult(
            typeImage=type_image,
            modele="torchxrayvision-densenet121-res224-all",
            prediction=prediction,
            confiance=round(confidence, 2),
            observations=observations,
            recommandation="Faire confirmer le resultat par un radiologue, surtout si les symptomes sont presents.",
        )
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele="torchxrayvision-densenet121-res224-all",
            prediction="Analyse radiographie thorax indisponible",
            confiance=0,
            observations=[
                "Le modele radiographie thorax n'a pas pu analyser l'image.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Verifier l'installation du modele et relancer le service IA.",
        )


def get_xray_model(xrv):
    global _xray_model
    if _xray_model is None:
        _xray_model = xrv.models.DenseNet(weights="densenet121-res224-all")
        _xray_model.eval()
    return _xray_model


def score_to_percent(score: float) -> float:
    if 0 <= score <= 1:
        return score * 100
    return 100 / (1 + pow(2.718281828, -score))


def analyze_brain_mri_with_huggingface(
    image_bytes: bytes,
    type_image: str,
) -> ImageAnalysisResult | None:
    if type_image.upper() != "IRM":
        return None

    try:
        image = Image.open(BytesIO(image_bytes)).convert("RGB")
        classifier = get_brain_mri_pipeline()
        predictions = classifier(image)
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele=os.getenv("BRAIN_MRI_MODEL", "Devarshi/Brain_Tumor_Classification"),
            prediction="Modele IRM cerveau indisponible",
            confiance=0,
            observations=[
                "Le modele Hugging Face pour IRM cerveau n'a pas pu analyser l'image.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Installer transformers, verifier le modele BRAIN_MRI_MODEL, puis relancer le service IA.",
        )

    normalized = [
        {
            "label": item.get("label", "unknown"),
            "score": float(item.get("score", 0.0)) * 100,
        }
        for item in predictions
    ]
    normalized.sort(key=lambda item: item["score"], reverse=True)
    best = normalized[0] if normalized else {"label": "unknown", "score": 0.0}
    best_label = best["label"]
    best_score = best["score"]

    if is_normal_label(best_label):
        prediction = "Normal probable"
    else:
        prediction = f"Suspicion de tumeur cerebrale: {humanize_tumor_label(best_label)}"

    observations = [
        f"{humanize_tumor_label(item['label'])}: {item['score']:.1f}%"
        for item in normalized[:4]
    ]
    observations.append("Modele de classification IRM cerveau via Hugging Face.")

    return ImageAnalysisResult(
        typeImage=type_image,
        modele=os.getenv("BRAIN_MRI_MODEL", "Devarshi/Brain_Tumor_Classification"),
        prediction=prediction,
        confiance=round(best_score, 2),
        observations=observations,
        recommandation="Faire confirmer le resultat par un radiologue avec l'examen IRM complet.",
    )


def get_brain_mri_pipeline():
    global _brain_mri_pipeline
    if _brain_mri_pipeline is None:
        from transformers import pipeline

        model_name = os.getenv("BRAIN_MRI_MODEL", "Devarshi/Brain_Tumor_Classification")
        _brain_mri_pipeline = pipeline("image-classification", model=model_name)
    return _brain_mri_pipeline


def is_normal_label(label: str) -> bool:
    normalized = label.lower().replace("-", "_").replace(" ", "_")
    return normalized in {"normal", "no_tumor", "notumor", "no_tumour", "not_tumor"}


def humanize_tumor_label(label: str) -> str:
    normalized = label.lower().replace("-", "_").replace(" ", "_")
    labels = {
        "glioma": "gliome",
        "meningioma": "meningiome",
        "pituitary": "tumeur hypophysaire",
        "pituitary_tumor": "tumeur hypophysaire",
        "no_tumor": "normal",
        "notumor": "normal",
        "normal": "normal",
    }
    return labels.get(normalized, label)


def analyze_with_vision_model(
    image_bytes: bytes,
    content_type: str,
    type_image: str,
) -> ImageAnalysisResult | None:
    api_key = os.getenv("VISION_API_KEY") or os.getenv("GROQ_API_KEY") or os.getenv("OPENAI_API_KEY")
    base_url = os.getenv("VISION_BASE_URL", "https://api.groq.com/openai/v1")
    model = os.getenv("VISION_MODEL", "meta-llama/llama-4-scout-17b-16e-instruct")

    if not api_key:
        return None

    image_base64 = base64.b64encode(image_bytes).decode("utf-8")
    prompt = f"""
Tu es un assistant d'aide a l'analyse d'images medicales.
Analyse cette image de type {type_image}.

Retourne uniquement un JSON valide avec ces champs:
{{
  "prediction": "hypothese principale courte",
  "confiance": nombre entre 0 et 100,
  "observations": ["3 a 5 signes visibles ou limites de l'image"],
  "recommandation": "prochaine etape clinique prudente"
}}

Regles:
- Ne dis jamais que c'est un diagnostic certain.
- Si l'image ne permet pas de conclure, dis-le clairement.
- Si tu suspectes fracture, entorse, tumeur, infection, pneumonie, lesion ou anomalie, formule "suspicion de ...".
- Si l'image n'est pas adaptee a ce type d'analyse, explique pourquoi.
"""

    payload = {
        "model": model,
        "messages": [
            {
                "role": "user",
                "content": [
                    {"type": "text", "text": prompt},
                    {
                        "type": "image_url",
                        "image_url": {
                            "url": f"data:{content_type};base64,{image_base64}"
                        },
                    },
                ],
            }
        ],
        "temperature": 0.1,
        "max_tokens": 700,
    }

    try:
        response = requests.post(
            f"{base_url.rstrip('/')}/chat/completions",
            headers={
                "Authorization": f"Bearer {api_key}",
                "Content-Type": "application/json",
            },
            json=payload,
            timeout=60,
        )
        response.raise_for_status()
        message = response.json()["choices"][0]["message"]["content"]
        data = extract_json(message)

        return ImageAnalysisResult(
            typeImage=type_image,
            modele=model,
            prediction=data.get("prediction", "Analyse visuelle non concluante"),
            confiance=float(data.get("confiance", 0)),
            observations=list(data.get("observations", []))[:5],
            recommandation=data.get(
                "recommandation",
                "Faire valider l'image par un medecin radiologue.",
            ),
        )
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele=f"{model} (erreur appel vision)",
            prediction="Analyse visuelle indisponible",
            confiance=0,
            observations=[
                "Le service vision n'a pas pu analyser l'image.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Verifier la cle API, le modele vision et relancer l'analyse.",
        )


def extract_json(text: str) -> dict:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = cleaned.strip("`")
        cleaned = cleaned.replace("json", "", 1).strip()

    start = cleaned.find("{")
    end = cleaned.rfind("}")
    if start >= 0 and end >= start:
        cleaned = cleaned[start : end + 1]

    return json.loads(cleaned)


def prototype_result(image_bytes: bytes, type_image: str) -> ImageAnalysisResult:
    image = Image.open(BytesIO(image_bytes)).convert("L")
    stats = ImageStat.Stat(image)
    brightness = float(stats.mean[0] / 255.0)
    contrast = float(stats.stddev[0] / 255.0)

    return ImageAnalysisResult(
        typeImage=type_image,
        modele="prototype-local-sans-modele-medical",
        prediction="Modele vision non configure",
        confiance=0,
        observations=[
            f"Luminosite moyenne: {brightness:.2f}",
            f"Contraste global: {contrast:.2f}",
            "Aucune cle API vision n'est configuree, donc je ne peux pas identifier une maladie.",
            "Configurer VISION_API_KEY pour obtenir des hypotheses medicales depuis l'image.",
        ],
        recommandation="Configurer un modele vision ou un modele medical entraine avant analyse clinique.",
    )
