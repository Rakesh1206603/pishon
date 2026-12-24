# Going live for ₹0

Enough to give Cashfree a real URL to review, at no cost. This is a
**staging-and-review** setup — see "When to move off this" at the end.

| Piece | Where | Cost |
|---|---|---|
| Storefront | Cloudflare Pages | ₹0 |
| API | Render free (Docker) | ₹0 |
| Database | Neon free Postgres | ₹0 |
| TLS | Automatic on both | ₹0 |
| Address | `pishon.pages.dev` | ₹0 |

**Total: ₹0.** A domain is optional — see step 7.

---

## 1. Put the code on GitHub

Render and Cloudflare both deploy from a repository.

```powershell
cd C:\Users\acer\pishon-shop
git init
git add .
git commit -m "Pishon shop"
```

Create an **empty private** repo on GitHub, then:

```powershell
git remote add origin https://github.com/<you>/pishon-shop.git
git branch -M main
git push -u origin main
```

`.gitignore` at the repository root excludes `.env`, `uploads/`, `logs/`,
keys and certificates. Confirm before you push:

```powershell
git status --short | Select-String "\.env|\.key|\.pem|uploads/"
```

That should print nothing. Secrets belong in the Render and Cloudflare
dashboards, never in the repository.

## 2. Database — Neon

1. Sign up at **neon.tech**, create a project in **Singapore**.
2. Copy the connection details. Neon shows a `postgresql://` URL; Java needs
   the `jdbc:` form:

```
DB_URL       jdbc:postgresql://ep-xxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require
DB_USER      neondb_owner
DB_PASSWORD  (from Neon)
```

`sslmode=require` is not optional — Neon refuses plaintext connections.

Free tier: 0.5 GB storage, compute sleeps after 5 minutes idle and wakes in
about a second. Fine for this.

## 3. API — Render

**New → Blueprint**, point at your repo. Render reads `render.yaml`.

Set these in the dashboard (they are marked `sync: false`, so Render asks):

| Variable | Value |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | from Neon |
| `ADMIN_OWNER_EMAIL` | your email |
| `PISHON_UPI_VPA` | your UPI ID |
| `PISHON_AYUSH_LICENCE` | your licence number |
| `API_BASE_URL` | `https://pishon-api.onrender.com` |
| `APP_BASE_URL` | `https://pishon.pages.dev` *(fill after step 4)* |

Leave Cashfree and Brevo blank for now. `JWT_SECRET` is generated for you.

The first build takes 5–10 minutes. When it finishes, **read the owner
password out of the logs — it is printed once**:

```
OWNER ACCOUNT CREATED
  email    : you@example.com
  password : <random>
```

Change it immediately after signing in.

## 4. Storefront — Cloudflare Pages

**Workers & Pages → Create → Pages → Connect to Git.**

| Setting | Value |
|---|---|
| Root directory | `storefront` |
| Build command | `npm ci && npx ng build --configuration production` |
| Build output directory | `dist/storefront/browser` |

Then **Settings → Environment variables**:

```
API_ORIGIN = https://pishon-api.onrender.com
```

That is read by `functions/api/[[path]].js`, which proxies `/api/*` to Render.
Because the shop and the API end up same-origin, **there is no CORS to
configure** and the API hostname can change without rebuilding.

Go back to Render and set `APP_BASE_URL` to your Pages URL.

## 5. Keep the API awake

Render free sleeps after 15 minutes idle and takes 40–60s to wake. A reviewer
hitting a cold site may read it as broken.

Add a free monitor — **cron-job.org** or **UptimeRobot** — pinging
`https://pishon-api.onrender.com/actuator/health` every 10 minutes.

## 6. Fill in the shop

Sign in at `https://pishon.pages.dev/admin`.

**Settings** — all nine go-live blockers:

- Support phone, business email, AYUSH licence number
- Sender address for parcels
- **About us**, Shipping, Returns & refunds, Privacy, Terms

**Settings → Business** — upload your logo.
**Products** — upload real photographs, check the copy, run claims review,
publish.

Then open each page yourself and read it as a stranger would:

```
/            /about      /contact
/terms       /privacy    /shipping    /returns
```

## 7. Submit to Cashfree

Website URL: `https://pishon.pages.dev`

Leave **"Share test login details"** unchecked — your shop is public, and the
reviewer must never get admin credentials.

Apply to **PayU in parallel**. Same documents; one hold then does not cost
you three weeks.

If either holds the application specifically over the subdomain, buy a `.in`
(~₹900) and add it in Cloudflare Pages → Custom domains. You would then be
spending that money against a stated reason rather than a guess.

---

## Two limits of this setup, stated plainly

**Uploads do not survive a restart.** Render's free disk is wiped on every
deploy and sleep cycle, so your uploaded logo and product photographs will
disappear. For the review period, re-upload after a deploy. The real fixes are
Cloudinary's free tier or moving to the Oracle VM.

**Cold starts are 40–60 seconds.** The monitor in step 5 mostly hides this,
but the first visitor after an outage will wait.

## When to move off this

Move to the **Oracle Cloud Always Free VM** ([DEPLOYMENT.md](DEPLOYMENT.md))
once any of these is true:

- You are taking real orders — cold starts cost sales.
- You need uploads to persist.
- Render's 5 GB/month bandwidth starts to bind.

Oracle is also ₹0, always on, with a real disk. It just needs an afternoon of
setup, which is why it is not the first step.
