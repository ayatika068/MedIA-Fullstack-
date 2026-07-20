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
_pneumonia_model = None
_tuberculosis_model = None
_bone_fracture_model = None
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

    fracture_result = analyze_bone_fracture_with_local_model(content, type_image)
    if fracture_result:
        return fracture_result

    xray_result = analyze_chest_xray_with_local_models(content, type_image)
    if xray_result:
        return xray_result

    brain_mri_result = analyze_brain_mri_with_huggingface(content, type_image)
    if brain_mri_result:
        return brain_mri_result

    vision_result = analyze_with_vision_model(content, content_type, type_image)
    if vision_result:
        return vision_result

    return prototype_result(content, type_image)


def analyze_bone_fracture_with_local_model(
    image_bytes: bytes,
    type_image: str,
) -> ImageAnalysisResult | None:
    """Analyse exclusivement les radiographies de la main avec le modèle de fracture."""
    if type_image.upper() not in {"RADIOGRAPHIE_MAIN", "RADIOGRAPHIE_OSSEUSE"}:
        return None

    try:
        import torch
        from torchvision import transforms

        model = get_bone_fracture_model()
        image = Image.open(BytesIO(image_bytes)).convert("RGB")
        transform = transforms.Compose([
            transforms.Resize((150, 150)),
            transforms.ToTensor(),
        ])
        tensor = transform(image).unsqueeze(0)

        with torch.no_grad():
            fracture_probability = float(torch.sigmoid(model(tensor)).squeeze().item())

        fracture_score = fracture_probability * 100
        no_fracture_score = (1 - fracture_probability) * 100
        has_fracture = fracture_probability >= 0.5

        return ImageAnalysisResult(
            typeImage=type_image,
            modele="bone_fracture_model.pth (CNN - fractures de la main)",
            prediction=(
                "Suspicion de fracture osseuse"
                if has_fracture
                else "Pas de fracture detectee par le modele"
            ),
            confiance=round(fracture_score if has_fracture else no_fracture_score, 2),
            observations=[
                f"Probabilite de fracture: {fracture_score:.1f}%",
                f"Probabilite sans fracture: {no_fracture_score:.1f}%",
                "Resultat issu d'un modele binaire de classification de radiographies de la main.",
            ],
            recommandation=(
                "Faire confirmer toute suspicion par un radiologue et la mettre en relation avec l'examen clinique."
            ),
        )
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele="bone_fracture_model.pth",
            prediction="Analyse de fracture indisponible",
            confiance=0,
            observations=[
                "Le modele de fracture n'a pas pu analyser l'image.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Verifier la presence du modele et relancer le service IA.",
        )


def analyze_chest_xray_with_local_models(
    image_bytes: bytes,
    type_image: str,
) -> ImageAnalysisResult | None:
    if type_image.upper() != "RADIOGRAPHIE":
        return None

    try:
        import torch
        from torchvision import transforms
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele="pneumonia_model-non-disponible",
            prediction="Modele radiographie thorax non disponible",
            confiance=0,
            observations=[
                "PyTorch ou TorchVision n'est pas installe correctement.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Installer torch et torchvision puis relancer le service IA.",
        )

    try:
        pneumonia_model = get_pneumonia_model()
        tuberculosis_model = get_tuberculosis_model()
        image = Image.open(BytesIO(image_bytes)).convert("RGB")
        transform = transforms.Compose([
            transforms.Resize((224, 224)),
            # Meme pretraitement que dans le notebook d'entrainement.
            transforms.Grayscale(num_output_channels=3),
            transforms.ToTensor(),
            transforms.Normalize(
                mean=[0.485, 0.456, 0.406],
                std=[0.229, 0.224, 0.225],
            ),
        ])
        tensor = transform(image).unsqueeze(0)
        with torch.no_grad():
            pneumonia_probabilities = torch.softmax(pneumonia_model(tensor)[0], dim=0).cpu()
            tuberculosis_probabilities = torch.softmax(tuberculosis_model(tensor)[0], dim=0).cpu()

        pneumonia_score = float(pneumonia_probabilities[1]) * 100
        # Classes du modele a trois sorties : NORMAL, PNEUMONIA, TUBERCULOSIS.
        tuberculosis_score = float(tuberculosis_probabilities[2]) * 100
        pneumonia_normal_score = float(pneumonia_probabilities[0]) * 100
        tuberculosis_normal_score = float(tuberculosis_probabilities[0]) * 100

        highest_abnormal_score = max(pneumonia_score, tuberculosis_score)
        is_abnormal = highest_abnormal_score >= 50
        if not is_abnormal:
            prediction = "Normal"
            confidence = min(pneumonia_normal_score, tuberculosis_normal_score)
            conclusion = "Image classee normale par les deux modeles."
        elif pneumonia_score >= tuberculosis_score:
            prediction = "Anormal : suspicion de pneumonie"
            confidence = pneumonia_score
            conclusion = "Le modele pneumonie classe l'image comme anormale."
        else:
            prediction = "Anormal : suspicion de tuberculose"
            confidence = tuberculosis_score
            conclusion = "Le modele tuberculose classe l'image comme anormale."

        observations = [
            f"Pneumonie: {pneumonia_score:.1f}%",
            f"Tuberculose: {tuberculosis_score:.1f}%",
            conclusion,
        ]

        return ImageAnalysisResult(
            typeImage=type_image,
            modele="pneumonia_model.pth + tuberculosis_model.pth (ResNet18)",
            prediction=prediction,
            confiance=round(confidence, 2),
            observations=observations,
            recommandation="Faire confirmer le resultat par un radiologue, surtout si les symptomes sont presents.",
        )
    except Exception as exc:
        return ImageAnalysisResult(
            typeImage=type_image,
            modele="modeles locaux ResNet18",
            prediction="Analyse radiographie thorax indisponible",
            confiance=0,
            observations=[
                "Le modele radiographie thorax n'a pas pu analyser l'image.",
                f"Detail technique: {str(exc)[:180]}",
            ],
            recommandation="Verifier l'installation du modele et relancer le service IA.",
        )


def get_pneumonia_model():
    global _pneumonia_model
    if _pneumonia_model is None:
        _pneumonia_model = load_resnet18("pneumonia_model.pth", num_classes=2)
    return _pneumonia_model


def get_tuberculosis_model():
    global _tuberculosis_model
    if _tuberculosis_model is None:
        _tuberculosis_model = load_resnet18("tuberculosis_model.pth", num_classes=3)
    return _tuberculosis_model


def get_bone_fracture_model():
    global _bone_fracture_model
    if _bone_fracture_model is None:
        _bone_fracture_model = load_bone_fracture_model("bone_fracture_model.pth")
    return _bone_fracture_model


def load_bone_fracture_model(filename: str):
    """Charge l'architecture correspondant exactement au checkpoint fourni."""
    import torch
    import torch.nn as nn

    class BoneFractureCNN(nn.Module):
        def __init__(self):
            super().__init__()
            self.conv1 = nn.Conv2d(3, 64, kernel_size=3, padding=1)
            self.conv2 = nn.Conv2d(64, 128, kernel_size=3, padding=1)
            self.conv3 = nn.Conv2d(128, 256, kernel_size=3, padding=1)
            self.pool = nn.MaxPool2d(kernel_size=2, stride=2)
            self.fc1 = nn.Linear(256 * 18 * 18, 256)
            self.fc2 = nn.Linear(256, 1)

        def forward(self, tensor):
            tensor = self.pool(torch.relu(self.conv1(tensor)))
            tensor = self.pool(torch.relu(self.conv2(tensor)))
            tensor = self.pool(torch.relu(self.conv3(tensor)))
            tensor = torch.flatten(tensor, 1)
            tensor = torch.relu(self.fc1(tensor))
            return self.fc2(tensor)

    model_path = os.path.join(os.path.dirname(__file__), "models", filename)
    if not os.path.isfile(model_path):
        raise FileNotFoundError(f"Modele local introuvable: {model_path}")

    model = BoneFractureCNN()
    state_dict = torch.load(model_path, map_location="cpu", weights_only=True)
    model.load_state_dict(state_dict)
    model.eval()
    return model


def load_resnet18(filename: str, num_classes: int):
    import torch
    import torch.nn as nn
    from torchvision import models

    model_path = os.path.join(os.path.dirname(__file__), "models", filename)
    if not os.path.isfile(model_path):
        raise FileNotFoundError(f"Modele local introuvable: {model_path}")

    model = models.resnet18(weights=None)
    model.fc = nn.Linear(model.fc.in_features, num_classes)
    state_dict = torch.load(model_path, map_location="cpu", weights_only=True)
    model.load_state_dict(state_dict)
    model.eval()
    return model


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
