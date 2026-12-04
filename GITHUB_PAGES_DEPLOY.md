# Deploy NextStop with GitHub Pages

GitHub Pages hosts the public frontend only. The Java/Spring Boot API and PostgreSQL database must run on a separate HTTPS host. The Pages bundle is generated into `docs/` from the existing Spring static pages, so the app design remains the same.

## 1. Deploy the Java backend

Use a host that can run the included Dockerfile or Docker Compose and provide persistent PostgreSQL storage. Set these backend environment values in the hosting provider's private environment settings:

- `SPRING_PROFILES_ACTIVE=prod`
- `DATABASE_URL`, `DATABASE_DRIVER=org.postgresql.Driver`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD`
- `APP_BASE_URL=https://abhishekbabu62-lgtm.github.io/NextStop` (change this if the Pages URL differs)
- `APP_TOKEN_PEPPER` to a private random value
- `INITIAL_ADMIN_USERNAME`, `INITIAL_ADMIN_EMAIL`, and a unique `INITIAL_ADMIN_PASSWORD`
- `COOKIE_SECURE=true`, `SESSION_COOKIE_SAME_SITE=none`, and `CSRF_COOKIE_SAME_SITE=none`
- `APP_ALLOWED_ORIGINS=https://abhishekbabu62-lgtm.github.io` (origin only; do not add `/NextStop`)
- The SMTP and Twilio settings required for real email and SMS verification

Keep the database persistent and do not commit these values to GitHub. A free `github.io` frontend and a backend on another provider are cross-site; some mobile browsers block cross-site sign-in cookies. For reliable account sessions across browsers, use a custom domain for the frontend and an API subdomain under that same domain, such as `nextstop.example.com` and `api.nextstop.example.com`.

## 2. Point the Pages frontend at the backend

After the backend has an HTTPS address, open `docs/js/deployment-config.js` and set:

```js
window.NS_API_BASE_URL = 'https://YOUR-BACKEND-HOST';
```

Replace the placeholder with the backend origin, such as `https://api.example.com`, without a trailing slash. This file is public; never put passwords, database credentials, mail keys, or SMS tokens in it.

## 3. Build the Pages folder

From the project folder, run `scripts/build-github-pages.ps1`. It copies the existing frontend into `docs/` and adjusts its links for the repository URL `https://abhishekbabu62-lgtm.github.io/NextStop/`. Check that `docs/js/deployment-config.js` still contains your backend address afterward.

## 4. Publish from GitHub

Commit and push the changed project files, including `docs/`, to the repository's `main` branch. In GitHub, open **Settings → Pages**. Under **Build and deployment**, choose **Deploy from a branch**, select **main**, choose **/docs**, and save. GitHub Pages will publish the files in `docs/` at `https://abhishekbabu62-lgtm.github.io/NextStop/`.

Wait for the Pages deployment to finish, then open the published URL on a phone or computer. Sign-in, search, booking, email, and SMS features will work only when the Java backend is online and configured. GitHub Pages by itself cannot run those backend or database features.
