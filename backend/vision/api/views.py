from io import BytesIO
from PIL import Image, ImageStat
from rest_framework import viewsets, status
from rest_framework.decorators import api_view, parser_classes
from rest_framework.parsers import MultiPartParser
from rest_framework.response import Response
from .models import Clasificacion
from .serializers import ClasificacionSerializer

CLASSES = ["lancha", "rapido", "ferry", "otro", "android"]

@api_view(["GET"])
def health(request):
    return Response({"status": "ok", "classes": CLASSES})

def classify_image(image):
    image = image.convert("RGB").resize((224, 224))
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
    return name, confidence

class ClasificacionViewSet(viewsets.ModelViewSet):
    queryset = Clasificacion.objects.all().order_by("-creado")
    serializer_class = ClasificacionSerializer

    @parser_classes([MultiPartParser])
    def create(self, request):
        uploaded = request.FILES.get("foto")
        origen = request.data.get("origen", "web")
        if not uploaded:
            return Response({"detail": "Se requiere el campo foto."}, status=status.HTTP_400_BAD_REQUEST)
        try:
            image = Image.open(BytesIO(uploaded.read()))
            nombre, confianza = classify_image(image)
        except Exception as exc:
            return Response({"detail": f"Imagen invalida: {exc}"}, status=status.HTTP_400_BAD_REQUEST)
        registro = Clasificacion.objects.create(nombre=nombre, confianza=confianza, origen=origen)
        return Response(ClasificacionSerializer(registro).data, status=status.HTTP_201_CREATED)
