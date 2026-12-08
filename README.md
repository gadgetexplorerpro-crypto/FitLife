# FitLife – Diet & Fitness Planner (`com.fitlife.fyzapp`)

## Hosting Privacy Policy, Terms & Deletion URLs on GitHub Pages (No 404 Errors)

The static legal pages (`index.html`, `privacy-policy.html`, `terms-of-service.html`, `delete-account.html`, `delete-data.html`, and `404.html`) are placed in **both** `/docs` and the repository root `/` with `.nojekyll` and a GitHub Actions workflow (`.github/workflows/pages.yml`).

### How to Enable Your Live URLs
1. Push this project to a **Public** GitHub repository under your GitHub account (for example, `https://github.com/<your-username>/<your-repo>`). Note: `fitlife-official.github.io/fitlife-legal/` is only a placeholder example and will return 404 unless hosted on your own GitHub account.
2. Open your repository on GitHub and go to **Settings → Pages**.
3. Under **Build and deployment → Source**, pick **GitHub Actions** (or **Deploy from a branch** using `main` with either `/docs` or `/(root)`).
4. Once deployed, use your live URLs in Google Play Console:
   - **Privacy Policy:** `https://<your-username>.github.io/<your-repo>/privacy-policy.html`
   - **Terms of Service:** `https://<your-username>.github.io/<your-repo>/terms-of-service.html`
   - **Delete Account URL:** `https://<your-username>.github.io/<your-repo>/delete-account.html`
   - **Delete Data URL:** `https://<your-username>.github.io/<your-repo>/delete-data.html`
