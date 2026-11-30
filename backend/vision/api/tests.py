from io import BytesIO

from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import TestCase
from PIL import Image
from rest_framework.test import APIClient

from .models import Clasificacion


class ClasificacionApiTests(TestCase):
    def setUp(self):
        self.client = APIClient()

    def test_saves_tflite_prediction_from_android(self):
        response = self.client.post(
            "/api/clasificaciones/",
            {"nombre": "ferry", "confianza": 91.5, "origen": "android"},
            format="json",
        )

        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.data["clasificador"], "tflite_android")
        self.assertEqual(Clasificacion.objects.get().nombre, "ferry")

    def test_rejects_confidence_out_of_range(self):
        response = self.client.post(
            "/api/clasificaciones/",
            {"nombre": "ferry", "confianza": 101, "origen": "android"},
            format="json",
        )

        self.assertEqual(response.status_code, 400)
        self.assertFalse(Clasificacion.objects.exists())

    def test_classifies_uploaded_image_and_records_classifier_mode(self):
        image_buffer = BytesIO()
        Image.new("RGB", (32, 32), (220, 30, 20)).save(image_buffer, format="JPEG")
        image = SimpleUploadedFile("boat.jpg", image_buffer.getvalue(), content_type="image/jpeg")

        response = self.client.post(
            "/api/clasificaciones/",
            {"foto": image, "origen": "web"},
            format="multipart",
        )

        self.assertEqual(response.status_code, 201)
        self.assertIn(response.data["clasificador"], {"demo_por_color", "mobilenetv2"})
        self.assertEqual(Clasificacion.objects.get().origen, "web")
