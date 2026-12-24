# Deploying Pishon on free tiers

Two pieces: an Angular storefront (static files) and a Spring Boot API with a
Postgres database.

| Piece | Where | Cost |
|---|---|---|
| Storefront | Cloudflare Pages | ₹0, unlimited bandwidth |
| API + Postgres | Oracle Cloud Always Free ARM VM | ₹0, always on |
| TLS certificate | Caddy → Let's Encrypt, auto-renewing | ₹0 |
| **Domain** | Any registrar | **~₹900/year — the only fixed cost** |

A real domain is effectively mandatory: Cashfree's underwriting for Ayurvedic
will reject a `*.pages.dev` address, and your AYUSH licence number has to appear
on a site that looks like a real business.

---

## 1. The VM

Create an **Always Free ARM (Ampere)** instance, Ubuntu 24.04, 2 OCPU / 12 GB.

Two things trip people up:

- Oracle blocks ports at **two** layers. Open 80 and 443 in the VCN security
  list *and* in the instance firewall.
- Instances idling under 20% CPU for 7 days can be reclaimed. A lightweight
  uptime check prevents that.

```bash
sudo iptables -I INPUT -p tcp --dport 80  -j ACCEPT
sudo iptables -I INPUT -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

## 2. Dependencies

```bash
sudo apt update && sudo apt install -y openjdk-21-jdk postgresql git
```

## 3. Database

```bash
sudo -u postgres psql <<'SQL'
CREATE USER pishon WITH PASSWORD 'use-a-real-password';
CREATE DATABASE pishon OWNER pishon;
SQL
```

The app creates its own tables on first start (`ddl-auto=update`). That widens
the schema but never drops anything. Move to Flyway migrations before you start
making changes `update` cannot express — renaming a column, for instance.

## 4. Directories that must outlive a redeploy

Uploaded product photographs and your logo live on disk, not in the jar.

```bash
sudo mkdir -p /opt/pishon /var/pishon/uploads /var/pishon/logs
sudo chown -R $USER:$USER /opt/pishon /var/pishon
```

## 5. Configuration

```bash
cp backend/.env.example /opt/pishon/.env
chmod 600 /opt/pishon/.env      # readable only by its owner
nano /opt/pishon/.env
```

Generate the JWT secret properly — do not invent one by hand:

```bash
openssl rand -base64 48
```

Leave `ADMIN_OWNER_PASSWORD` **unset** in production. The owner password is then
randomly generated at first start and printed once to the log:

```bash
sudo journalctl -u pishon | grep -A3 "OWNER ACCOUNT"
```

Change it immediately after your first sign-in.

## 6. Build and run the API

```bash
cd /opt/pishon && git clone <your-repo> src && cd src/backend
./mvnw clean package -DskipTests
cp target/backend-0.0.1-SNAPSHOT.jar /opt/pishon/pishon.jar
```

`/etc/systemd/system/pishon.service`:

```ini
[Unit]
Description=Pishon shop API
After=network.target postgresql.service

[Service]
User=ubuntu
EnvironmentFile=/opt/pishon/.env
ExecStart=/usr/bin/java -Xmx768m -jar /opt/pishon/pishon.jar --spring.profiles.active=prod
SuccessExitStatus=143
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload && sudo systemctl enable --now pishon
sudo systemctl status pishon
```

## 7. TLS

Caddy gets and renews certificates by itself.

```bash
sudo apt install -y caddy
```

`/etc/caddy/Caddyfile`:

```
api.pishon.in {
    reverse_proxy localhost:8080
}
```

```bash
sudo systemctl reload caddy
```

## 8. Storefront

```bash
cd storefront
npm ci
npx ng build --configuration production
```

Upload `dist/storefront/browser` to Cloudflare Pages. Set **SPA fallback to
`/index.html`**, or deep links like `/track/abc` return 404 on refresh.

Point the storefront at your API by setting `API_BASE_URL` on the server and
adding a Cloudflare Pages redirect so `/api/*` proxies to `https://api.pishon.in/api/*`.

## 9. Go-live checklist

- [ ] Fill in every setting in **Admin → Settings**. The page refuses to switch
      to LIVE until all eight required fields are complete.
- [ ] Upload your real logo in **Admin → Settings → Business**.
- [ ] Upload real product photographs in **Admin → Products**.
- [ ] Register the Cashfree webhook at `https://api.pishon.in/api/payments/cashfree/webhook`.
- [ ] Switch `CASHFREE_BASE_URL` to `https://api.cashfree.com/pg` and use live keys.
- [ ] Run one real ₹1 transaction end to end, then refund it.
- [ ] Set up backups (below).

## 10. Backups

Nothing here backs itself up. Add a daily dump:

```bash
# /etc/cron.daily/pishon-backup
#!/bin/sh
set -e
STAMP=$(date +%Y%m%d)
sudo -u postgres pg_dump pishon | gzip > /var/pishon/backup/db-$STAMP.sql.gz
tar czf /var/pishon/backup/uploads-$STAMP.tar.gz -C /var/pishon uploads
find /var/pishon/backup -mtime +30 -delete
```

```bash
sudo mkdir -p /var/pishon/backup && sudo chmod +x /etc/cron.daily/pishon-backup
```

Copy these off the VM periodically. A backup that only exists on the machine it
is backing up is not a backup.

---

## What needs credentials you do not have yet

| Feature | Needs | Cost |
|---|---|---|
| Card / net banking checkout | Activated Cashfree account | ₹0 setup; 0% promo to 31 Mar 2027, then 1.95% + GST |
| Email alerts | `BREVO_API_KEY` + a verified sender address | Free to 300/day |
| Courier pickup | Shiprocket / Delhivery account | Per parcel |

COD and direct UPI need none of these and work today.

### Turning email on

Email is **built and wired**; it only waits on a key.

1. Create a free Brevo account and verify a sender address.
2. Put `BREVO_API_KEY` and `BREVO_FROM_EMAIL` in `/opt/pishon/.env`.
3. Turn on **Admin → Settings → Payments & alerts → Email**.

What it sends:

| Trigger | Goes to |
|---|---|
| New order | Owner |
| UPI payment awaiting verification | Owner |
| Order placed | Customer, with their tracking link |
| Parcel shipped | Customer, with courier and AWB |
| Delivered / cancelled | Customer |

Sending is **fail-soft by design**: it runs on a background thread, and a bad
key or a Brevo outage logs a warning without affecting the order. The database
notification is the system of record; email is only an extra channel. Customer
email is optional at checkout, so buyers who leave it blank simply get none.

## Not built yet

- **Browser push.** Would need VAPID keys, a service worker and a subscription
  store. Free, but a real piece of work; the dashboard already polls every 20s
  and email now covers being away from the screen.
- **WhatsApp alerts.** The Business API bills per conversation, so instead each
  order has a free **Message on WhatsApp** button that opens a prefilled
  click-to-chat message you send by hand.
- **Automated courier booking.** AWB numbers are entered by hand, by design —
  inventing one would mean printing a tracking number no courier issued.
- **Barcodes on labels.** The courier issues those.
