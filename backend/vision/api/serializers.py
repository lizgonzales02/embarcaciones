from rest_framework import serializers
from .models import Clasificacion
class ClasificacionSerializer(serializers.ModelSerializer):
    class Meta:
        model = Clasificacion
        fields = ["id", "nombre", "confianza", "origen", "clasificador", "creado"]
        read_only_fields = ["id", "creado"]

    def validate_confianza(self, value):
        if not 0 <= value <= 100:
            raise serializers.ValidationError("La confianza debe estar entre 0 y 100.")
        return value
