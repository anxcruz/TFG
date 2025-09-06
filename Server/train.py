import os
import io
import shutil
from google.oauth2.credentials import Credentials
from googleapiclient.discovery import build
from googleapiclient.http import MediaIoBaseDownload, MediaFileUpload
from ultralytics import YOLO

# ===============================
# 🔐 CREDENCIALES DE GOOGLE DRIVE
# ===============================
CLIENT_ID = ""
CLIENT_SECRET = ""
ACCESS_TOKEN = ""
REFRESH_TOKEN = ""

creds = Credentials(
    ACCESS_TOKEN,
    refresh_token=REFRESH_TOKEN,
    token_uri="https://oauth2.googleapis.com/token",
    client_id=CLIENT_ID,
    client_secret=CLIENT_SECRET,
    scopes=["https://www.googleapis.com/auth/drive.file"]
)
service = build("drive", "v3", credentials=creds)

# =========================
# 📂 RUTAS LOCALES DE TRABAJO
# =========================
BASE_LOCAL_DIR = "descargas/EtiquetaEmotions"
DATASET_DIR = "dataset"
MODELO_LOCAL_PATH = "modelo_entrenado.pt"

# ================
# 🔁 UTILIDADES
# ================
def list_folders(parent_id):
    query = f"'{parent_id}' in parents and mimeType='application/vnd.google-apps.folder' and trashed = false"
    results = service.files().list(q=query, fields="files(id, name)").execute()
    return results.get("files", [])

def list_images(folder_id):
    query = f"'{folder_id}' in parents and mimeType contains 'image/' and trashed = false"
    results = service.files().list(q=query, fields="files(id, name)").execute()
    return results.get("files", [])

def download_image(file_id, local_path):
    request = service.files().get_media(fileId=file_id)
    os.makedirs(os.path.dirname(local_path), exist_ok=True)
    with io.FileIO(local_path, 'wb') as f:
        downloader = MediaIoBaseDownload(f, request)
        done = False
        while not done:
            status, done = downloader.next_chunk()

def get_or_create_folder(name, parent_id=None):
    query = f"name = '{name}' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
    if parent_id:
        query += f" and '{parent_id}' in parents"
    folders = service.files().list(q=query, fields="files(id, name)").execute().get("files", [])
    if folders:
        return folders[0]["id"]
    metadata = {'name': name, 'mimeType': 'application/vnd.google-apps.folder'}
    if parent_id:
        metadata["parents"] = [parent_id]
    folder = service.files().create(body=metadata, fields='id').execute()
    return folder["id"]

def upload_model(path):
    if not os.path.exists(path):
        print(f"❌ El modelo {path} no existe.")
        return
    print("☁️ Subiendo modelo a Google Drive...")
    root = get_or_create_folder("EtiquetaEmotions")
    modelos = get_or_create_folder("Modelos", parent_id=root)
    metadata = {'name': os.path.basename(path), 'parents': [modelos]}
    media = MediaFileUpload(path, mimetype='application/octet-stream')
    service.files().create(body=metadata, media_body=media, fields='id').execute()
    print("✅ Modelo subido correctamente.")

# ==================================
# 🧠 ENTRENAMIENTO DEL MODELO YOLOv8
# ==================================
def prepare_dataset():
    if os.path.exists(DATASET_DIR):
        shutil.rmtree(DATASET_DIR)
    os.makedirs(os.path.join(DATASET_DIR, "train"), exist_ok=True)
    os.makedirs(os.path.join(DATASET_DIR, "valid"), exist_ok=True)

    for perfil in os.listdir(BASE_LOCAL_DIR):
        perfil_path = os.path.join(BASE_LOCAL_DIR, perfil)
        if not os.path.isdir(perfil_path): continue
        for emocion in os.listdir(perfil_path):
            emocion_path = os.path.join(perfil_path, emocion)
            if not os.path.isdir(emocion_path): continue

            destino_train = os.path.join(DATASET_DIR, "train", emocion)
            destino_valid = os.path.join(DATASET_DIR, "valid", emocion)
            os.makedirs(destino_train, exist_ok=True)
            os.makedirs(destino_valid, exist_ok=True)

            imagenes = sorted([
                f for f in os.listdir(emocion_path)
                if f.lower().endswith((".jpg", ".jpeg", ".png"))
            ])

            if len(imagenes) == 1:
                shutil.copy(os.path.join(emocion_path, imagenes[0]), os.path.join(destino_train, imagenes[0]))
                shutil.copy(os.path.join(emocion_path, imagenes[0]), os.path.join(destino_valid, imagenes[0]))
            elif len(imagenes) > 1:
                mitad = len(imagenes) // 2
                for i, img in enumerate(imagenes):
                    origen = os.path.join(emocion_path, img)
                    destino = destino_train if i < mitad else destino_valid
                    shutil.copy(origen, os.path.join(destino, img))

def train_model():
    print("🧠 Entrenando modelo YOLOv8n-cls...")

    # Crea archivo data.yaml en el mismo directorio que el script
    data_yaml_path = os.path.abspath("data.yaml")
    with open(data_yaml_path, "w") as f:

        f.write("path: dataset\ntrain: train\nval: valid\n")

    model = YOLO("yolov8n-cls.pt")
    model.train(data=data_yaml_path, epochs=5, imgsz=64)
    model.export(format="pt")
    print("✅ Entrenamiento completo.")
    shutil.copy("runs/classify/train/weights/best.pt", MODELO_LOCAL_PATH)

# ==========================
# 🚀 EJECUCIÓN PRINCIPAL
# ==========================
def main():
    print("🔽 Descargando imágenes desde Google Drive...")
    root_id = get_or_create_folder("EtiquetaEmotions")
    perfiles = list_folders(root_id)
    for perfil in perfiles:
        perfil_id, perfil_name = perfil["id"], perfil["name"]
        emociones = list_folders(perfil_id)
        for emocion in emociones:
            emocion_id, emocion_name = emocion["id"], emocion["name"]
            images = list_images(emocion_id)
            for img in images:
                image_id, image_name = img["id"], img["name"]
                local_path = os.path.join(BASE_LOCAL_DIR, perfil_name, emocion_name, image_name)
                print(f"⬇️  {perfil_name}/{emocion_name}/{image_name}")
                download_image(image_id, local_path)

    print("\n✅ Descarga finalizada.")
    prepare_dataset()
    train_model()
    upload_model(MODELO_LOCAL_PATH)

if __name__ == "__main__":
    main()
