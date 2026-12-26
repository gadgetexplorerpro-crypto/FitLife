# FitLife – Diet & Fitness Planner (`com.fitlife.fyzapp`)

## Official GitHub Pages URLs for Google Play Console

Static legal and deletion pages are included in both `/` and `/docs`, supporting both `.html` and extensionless routes (`delete-account.html`, `delete-account/`, `delete-data.html`, `delete-data/`, `privacy-policy.html`, and `terms-of-service.html`).

### Play Console Data Safety & Legal URLs
- **Delete Account URL:** `https://fyzapptech.github.io/FitLife/delete-account.html`
- **Delete Data URL:** `https://fyzapptech.github.io/FitLife/delete-data.html`
- **Privacy Policy URL:** `https://fyzapptech.github.io/FitLife/privacy-policy.html`
- **Terms of Service URL:** `https://fyzapptech.github.io/FitLife/terms-of-service.html`

> **Important:** Use `https://<your-github-username>.github.io/<exact-repo-name>/delete-account.html` (NOT `github.com/.../blob/main/...`). Repository names are **case-sensitive** on GitHub Pages. You can customize, copy, and open your exact GitHub Pages URLs directly inside the app under **Profile → Support & Privacy → Delete Account & Data URLs**.

### GitHub Pages Setup (Required to Avoid 404)
1. Push this project to a **Public** repository on your GitHub account.
2. Open your repository on GitHub → **Settings → Pages**.
3. Under **Build and deployment → Source**, choose **GitHub Actions** (uses `.github/workflows/pages.yml`) or **Deploy from a branch** → branch **`main`** → folder **`/(root)`** (or **`/docs`**), then click **Save**.
4. Wait ~1 minute and verify `delete-account.html` and `delete-data.html` open cleanly before pasting them into Google Play Console.
