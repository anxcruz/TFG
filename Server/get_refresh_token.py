from google_auth_oauthlib.flow import InstalledAppFlow

CLIENT_ID = ""
CLIENT_SECRET = ""
SCOPES = ["https://www.googleapis.com/auth/drive.readonly"]

def main():
    flow = InstalledAppFlow.from_client_config(
        {
            "installed": {
                "client_id": CLIENT_ID,
                "client_secret": CLIENT_SECRET,
                "auth_uri": "https://accounts.google.com/o/oauth2/auth",
                "token_uri": "https://oauth2.googleapis.com/token"
            }
        },
        scopes=SCOPES,
    )
    creds = flow.run_local_server(port=0)

    print("\n✅ COPIA ESTO y úsalo en tu servidor:")
    print("REFRESH_TOKEN =", creds.refresh_token)
    print("ACCESS_TOKEN  =", creds.token)

if __name__ == "__main__":
    main()
