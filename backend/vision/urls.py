from django.contrib import admin
from django.urls import path
from vision.api.views import ClasificacionViewSet, health

urlpatterns = [
    path("admin/", admin.site.urls),
    path("api/health/", health),
    path("api/clasificaciones/", ClasificacionViewSet.as_view({"get": "list", "post": "create"})),
]
