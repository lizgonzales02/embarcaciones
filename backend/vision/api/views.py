from io import BytesIO
import json
from pathlib import Path
from PIL import Image
from rest_framework import viewsets, status
from rest_framework.decorators import api_view, parser_classes
from rest_framework.parsers import MultiPartParser
from rest_framework.response import Response
from .models import Clasificacion
from .serializers import ClasificacionSerializer

CLASSES = ["lancha", "rapido", "ferry", "otro"]
MODEL_PATH = Path(__file__).resolve().parents[2] / "model" / "model.keras"
LABELS_PATH = MODEL_PATH.parent / "labels.json"
_model = None
_labels = None

@api_view(["GET"])
def health(request):
    return Response({
        "status": "ok",
        "classes": _labels or CLASSES,
        "classifier": "mobilenetv2" if MODEL_PATH.exists() else "demo_por_color",
    })

def classify_image(image):
    image = image.convert("RGB").resize((224, 224))
    if MODEL_PATH.exists():
        global _model, _labels
        if _model is None:
            import tensorflow as tf
            with LABELS_PATH.open(encoding="utf-8") as labels_file:
                _labels = json.load(labels_file)
            _model = tf.keras.models.load_model(MODEL_PATH)
        import numpy as np
        pixels = np.asarray(image, dtype=np.float32)[None, ...]
        probabilities = _model.predict(pixels, verbose=0)[0]
        index = int(np.argmax(probabilities))
        return _labels[index], float(probabilities[index]) * 100, "mobilenetv2"

    pixels = list(image.getdata())
    mean = tuple(v / len(pixels) for v in (sum(p[0] for p in pixels), sum(p[1] for p in pixels), sum(p[2] for p in pixels)))
    r, g, b = mean
    # Heuristic demo classifier: replace with the exported Keras/TFLite model.
    if b > r * 1.10:
        name, confidence = "lancha", 72.0
    elif r > g * 1.12:
        name, confidence = "rapido", 68.0
    elif g > r * 1.08:
        name, confidence = "ferry", 65.0
    else:
        name, confidence = "otro", 60.0
    return name, confidence, "demo_por_color"

class ClasificacionViewSet(viewsets.ModelViewSet):
    queryset = Clasificacion.objects.all().order_by("-creado")
    serializer_class = ClasificacionSerializer

    @parser_classes([MultiPartParser])
    def create(self, request):
        uploaded = request.FILES.get("foto")
        origen = request.data.get("origen", "web")
        if not uploaded:
            serializer = ClasificacionSerializer(data=request.data)
            if not serializer.is_valid():
                return Response(serializer.errors, status=status.HTTP_400_BAD_REQUEST)
            registro = serializer.save(clasificador="tflite_android")
            return Response(ClasificacionSerializer(registro).data, status=status.HTTP_201_CREATED)
        try:
            image = Image.open(BytesIO(uploaded.read()))
            nombre, confianza, modo = classify_image(image)
        except (ValueError, OSError) as exc:
            return Response({"detail": f"Imagen invalida: {exc}"}, status=status.HTTP_400_BAD_REQUEST)
        registro = Clasificacion.objects.create(
            nombre=nombre, confianza=confianza, origen=origen, clasificador=modo
        )
        data = ClasificacionSerializer(registro).data
        return Response(data, status=status.HTTP_201_CREATED)
