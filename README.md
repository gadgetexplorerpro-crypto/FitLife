# FitLife – Diet & Fitness Planner (`com.fitlife.fyzapp`)

## Official GitHub Pages Legal & Deletion Portal (Google Play Console)

Static HTML pages for Google Play Data Safety and Store Listing are included in both `/` and `/docs`:
- `privacy-policy.html` (and `/privacy-policy/`)
- `terms-of-service.html` (and `/terms-of-service/`)
- `delete-account.html` (and `/delete-account/`)
- `delete-data.html` (and `/delete-data/`)

### How to Publish Live 200 OK URLs (Fix 404 in Google Play Console)
A GitHub Pages URL will return **404** until you push this repository to your own GitHub account and enable GitHub Pages:

1. Push this project to a **Public** repository on your GitHub account (for example: `https://github.com/<your-username>/<your-repo>`).
2. Open your repository on GitHub → **Settings → Pages**.
3. Under **Build and deployment → Source**, choose **GitHub Actions** (uses `.github/workflows/pages.yml`) or **Deploy from a branch** → branch **`main`** → folder **`/(root)`** (or **`/docs`**), then click **Save**.
4. Wait ~1–2 minutes for deployment to finish, then use your live URLs (replace `<your-username>` and `<your-repo>` with your exact GitHub username and case-sensitive repository name):
   - **Privacy Policy URL:** `https://<your-username>.github.io/<your-repo>/privacy-policy.html`
   - **Terms of Service URL:** `https://<your-username>.github.io/<your-repo>/terms-of-service.html`
   - **Delete Account URL:** `https://<your-username>.github.io/<your-repo>/delete-account.html`
   - **Delete Data URL:** `https://<your-username>.github.io/<your-repo>/delete-data.html`

> **Tip:** Inside the FitLife app, go to **Profile → Support & Privacy → Delete Account & Data URLs**, enter your GitHub username & repository name (or custom HTTPS URLs), and tap **Verify Live URLs (Check 200 OK)** to confirm every link returns **200 OK** before submitting to Google Play Console.
