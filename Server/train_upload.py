import os
import io
from google.oauth2.credentials import Credentials
from googleapiclient.discovery import build
from googleapiclient.http import MediaIoBaseDownload, MediaFileUpload

# ✅ Credenciales correctas
CLIENT_ID = ""
CLIENT_SECRET = ""
REFRESH_TOKEN = ""

# 📂 Directorio local de trabajo
BASE_LOCAL_DIR = "descargas/EtiquetaEmotions"
MODELO_LOCAL_PATH = "modelo_entrenado.pt"

# 🔐 Autenticación con Google Drive
creds = Credentials(
    None,
    refresh_token=REFRESH_TOKEN,
    token_uri="https://oauth2.googleapis.com/token",
    client_id=CLIENT_ID,
    client_secret=CLIENT_SECRET,
    scopes=["https://www.googleapis.com/auth/drive"]  # se requiere acceso completo para subir
)

service = build("drive", "v3", credentials=creds)

def list_folders(parent_id):
    query = f"'{parent_id}' in parents and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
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

def get_or_create_folder(folder_name, parent_id=None):
    query = f"name = '{folder_name}' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
    if parent_id:
        query += f" and '{parent_id}' in parents"

    folders = service.files().list(q=query, fields="files(id, name)").execute().get("files", [])
    if folders:
        return folders[0]["id"]

    file_metadata = {
        'name': folder_name,
        'mimeType': 'application/vnd.google-apps.folder'
    }
    if parent_id:
        file_metadata['parents'] = [parent_id]

    folder = service.files().create(body=file_metadata, fields='id').execute()
    return folder['id']

def upload_model(model_path):
    if not os.path.exists(model_path):
        print(f"❌ El modelo {model_path} no existe.")
        return

    print("☁️ Subiendo modelo a Google Drive...")
    root_folder_id = get_or_create_folder("EtiquetaEmotions")
    modelos_folder_id = get_or_create_folder("Modelos", parent_id=root_folder_id)

    file_metadata = {
        'name': os.path.basename(model_path),
        'parents': [modelos_folder_id]
    }
    media = MediaFileUpload(model_path, mimetype='application/octet-stream')
    service.files().create(body=file_metadata, media_body=media, fields='id').execute()
    print("✅ Modelo subido correctamente.")

def main():
    print("🔍 Buscando carpeta 'EtiquetaEmotions' en Google Drive...")
    root_query = "name = 'EtiquetaEmotions' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
    root_folder = service.files().list(q=root_query, fields="files(id, name)").execute().get("files", [])

    if not root_folder:
        print("❌ No se encontró la carpeta 'EtiquetaEmotions'.")
        return

    root_id = root_folder[0]["id"]
    perfiles = list_folders(root_id)
    print(f"📁 Perfiles encontrados: {len(perfiles)}")

    for perfil in perfiles:
        perfil_id, perfil_name = perfil["id"], perfil["name"]
        emociones = list_folders(perfil_id)

        for emocion in emociones:
            emocion_id, emocion_name = emocion["id"], emocion["name"]
            images = list_images(emocion_id)

            for image in images:
                image_id, image_name = image["id"], image["name"]
                local_path = os.path.join(BASE_LOCAL_DIR, perfil_name, emocion_name, image_name)
                print(f"⬇️  Descargando: {perfil_name}/{emocion_name}/{image_name}")
                download_image(image_id, local_path)

    print("\n✅ Descarga completa. Las imágenes están en: descargas/EtiquetaEmotions")

    # Subir modelo entrenado si existe
    upload_model(MODELO_LOCAL_PATH)

if __name__ == "__main__":
    main()