# Service IA images medicales

Microservice FastAPI appele par Spring Boot pour analyser les radiographies, scanners et IRM.

## Lancer le service

```powershell
cd ai-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8001
```

## Installer MONAI

MONAI est ajoute dans `requirements.txt`. Pour l'installer dans le service IA:

```powershell
cd C:\Users\EMSI\Desktop\6solutions\ai-service
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

Verification rapide:

```powershell
python -c "import monai; print(monai.__version__)"
```

## Modele radiographie thorax

Le service utilise TorchXRayVision pour les images avec le type `RADIOGRAPHIE`.
Le modele charge est:

```python
xrv.models.DenseNet(weights="densenet121-res224-all")
```

Il retourne une orientation `Suspicion de pneumonie`, `Image non concluante` ou `Normal probable`, a partir des scores `Pneumonia` et `Lung Opacity`.

## Modele de fracture osseuse

Le checkpoint local `models/bone_fracture_model.pth` est charge pour le type
`RADIOGRAPHIE_MAIN` (choix **Radiographie de la main** dans l'interface).
Il attend une radiographie de la main RGB redimensionnee en 150 × 150 pixels et
retourne une probabilite de fracture. Ce resultat est une aide au triage et doit
etre confirme par un radiologue.

## Modele IRM cerveau

Le service utilise Hugging Face Transformers pour les images avec le type `IRM`.
Le modele par defaut est configurable avec:

```powershell
$env:BRAIN_MRI_MODEL="Devarshi/Brain_Tumor_Classification"
```

Il retourne une orientation `Normal probable` ou `Suspicion de tumeur cerebrale`, selon la classe predite par le modele.

Installation des dependances:

```powershell
pip install -r requirements.txt
```

## Activer l'analyse visuelle

Sans cle API vision, le service repond seulement que le modele n'est pas configure.

Dans le PowerShell du service IA, definir une cle avant de lancer `uvicorn`:

```powershell
$env:VISION_API_KEY="TA_CLE_API"
$env:VISION_BASE_URL="https://api.groq.com/openai/v1"
$env:VISION_MODEL="meta-llama/llama-4-scout-17b-16e-instruct"
uvicorn main:app --host 0.0.0.0 --port 8001
```

Tu peux changer `VISION_BASE_URL` et `VISION_MODEL` pour utiliser un autre fournisseur compatible OpenAI.

Spring Boot appelle par defaut:

```text
http://localhost:8001/predict
```

Le resultat reste une aide a l'orientation: il peut suggerer une suspicion visible, mais ne remplace pas un radiologue ni un examen clinique.
