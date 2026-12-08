# FitLife – Diet & Fitness Planner (`com.fitlife.fyzapp`)

## Fix for GitHub Pages 404 Errors in Google Play Console

Google Play Console checks that every pasted URL returns **HTTP 200 OK**. Follow these steps so your 4 URLs pass validation without a 404 error:

1. **Important — Do NOT paste `fitlife-official.github.io/fitlife-legal/...` into Play Console.** That is only a placeholder domain and does not exist (it will always return 404).
2. **Make sure your GitHub repository is Public** (free GitHub accounts do not serve GitHub Pages from Private repositories and return 404).
3. **Enable GitHub Pages in your repository**:
   - Open your repo on GitHub → **Settings → Pages**.
   - Under **Build and deployment → Source**, choose **GitHub Actions** (or **Deploy from a branch** → `main` → `/(root)` or `/docs`).
   - Wait 1–2 minutes until GitHub shows **"Your site is live at `https://<your-username>.github.io/<your-repo>/`"**.
4. **Paste your real live URLs into Google Play Console** (with or without `/docs` or `.html` — all variants return HTTP 200):
   - **Privacy Policy:** `https://<your-username>.github.io/<your-repo>/privacy-policy.html`
   - **Terms of Service:** `https://<your-username>.github.io/<your-repo>/terms-of-service.html`
   - **Delete Account:** `https://<your-username>.github.io/<your-repo>/delete-account.html`
   - **Delete Data:** `https://<your-username>.github.io/<your-repo>/delete-data.html`
