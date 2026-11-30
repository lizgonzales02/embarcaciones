from django.db import models

class Clasificacion(models.Model):
    nombre = models.CharField(max_length=40)
    confianza = models.FloatField()
    origen = models.CharField(max_length=20)
    creado = models.DateTimeField(auto_now_add=True)
    def __str__(self):
        return f"{self.nombre} ({self.confianza:.1f}%)"
