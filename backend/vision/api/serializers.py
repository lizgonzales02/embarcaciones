from rest_framework import serializers
from .models import Clasificacion
class ClasificacionSerializer(serializers.ModelSerializer):
    class Meta:
        model = Clasificacion
        fields = ["id", "nombre", "confianza", "origen", "creado"]
        read_only_fields = ["id", "creado"]
