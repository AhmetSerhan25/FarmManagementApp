# Farm Management Application (CS102 - Group g1A)

Object-oriented JavaFX desktop application for livestock, inventory, rations, veterinary care, financial analytics, and staff management.

## How to Run (IntelliJ IDEA)
1. Unzip `FarmManagementApp.zip`.
2. In IntelliJ IDEA, choose **File -> Open** and select the `FarmManagementApp/pom.xml` file (choose **Open as Project**).
3. Wait for Maven to download JavaFX and Gson dependencies (JDK 17 or JDK 21 recommended).
4. Run `src/main/java/com/farm/Launcher.java` (or run `mvn javafx:run` in the terminal).

## Demo Login Credentials
| Role | Username | Password | Allowed Screens |
|------|----------|----------|-----------------|
| Admin | `gokmen` | `1234` | All 7 modules |
| Veterinarian | `alper_vet` | `1234` | Dashboard, Livestock, Inventory, Rations, Veterinary |
| Cattle Handler | `ahmet_sigir` | `1234` | Dashboard, Livestock, Inventory, Rations |
| Coop Worker | `kemal` | `1234` | Dashboard, Livestock, Inventory, Rations |

On the first launch after this update, all existing accounts are initialized with password `1234` once. Password changes made afterward are preserved on later launches. Change the shared initial password after signing in; it is intended only for local/demo use.

## Password Recovery Email

The desktop app sends reset-code requests to the hosted service in `email-service/`. Gmail OAuth credentials stay on the server and are never included in the desktop app. The hosted service uses the Gmail API over HTTPS and applies per-IP and per-recipient rate limits. Configure the recovery email for each account in **Staff & Admin Management**.

To deploy on Render:
1. Push this project to a private GitHub repository and create a Render Blueprint from its `render.yaml`.
2. In Google Cloud Console, create a project and enable the Gmail API. For a personal Gmail sender, choose **Personal** as the OAuth audience and create a **Web application** OAuth client using the same Google account that will send email.
3. After the Render service deploys, add its callback URL (`https://<render-service-url>/oauth/google/callback`) as an authorized redirect URI for the OAuth client.
4. In Render environment settings, add `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GMAIL_SENDER`, and a strong random `OAUTH_SETUP_KEY`. Never add secrets to source code or send them in chat.
5. Open `https://<render-service-url>/admin/google/authorize`, enter the setup key, and grant the Gmail send permission. Copy the refresh token shown after authorization into Render as `GOOGLE_REFRESH_TOKEN`, then redeploy. Remove `OAUTH_SETUP_KEY` from Render after setup.
6. Copy the service HTTPS URL into `src/main/resources/com/farm/persistence/email-service.properties` as `reset.api.url`; rebuild and restart the desktop app.

The Gmail API avoids Render's outbound SMTP port restrictions, so this service can use a Free web instance. The app code expires after 10 minutes and permits up to five verification attempts. The hosted service URL is public configuration; OAuth credentials remain exclusively in Render. The service limits requests per recipient and IP in memory, so keep it to one Render instance unless a shared rate-limit store is added. Google's Personal audience mode is limited to the account that created it; if using Google Workspace, use an organization-approved OAuth configuration instead.

Farm data is stored in `%USERPROFILE%\.farm-management-app\farm_data.json` by default, with a `.bak` copy after successful updates. If the main file is unreadable, the app offers to restore the validated backup and preserves the damaged file separately. Set the Java system property `-Dfarm.data.path=<path>` to select a different location. On first launch, an existing `farm_data.json` in the working directory or its parent is reused.
