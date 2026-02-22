
# 📧 How to Setup Email Sending for SafeShare

The SafeShare application sends emails using Gmail SMTP. For this to work, you need to configure your Gmail credentials securely.

**Note:** You **cannot** use your regular Gmail password. You must generate an **App Password**.

## Step 1: Generate a Gmail App Password

1.  Go to your **[Google Account Security](https://myaccount.google.com/security-checkup)** page.
2.  Ensure **2-Step Verification** is turned **ON**.
    *   *You cannot create an App Password if 2-Step Verification is off.*
3.  Go to the search bar at the top and search for "**App passwords**".
4.  Click on **App passwords**.
5.  Type a name for the app (e.g., "SafeShare App") and click **Create**.
6.  Google will generate a 16-character password (e.g., `abcd efgh ijkl mnop`). **Copy this password.**

## Step 2: Configure SafeShare

### Option A: Running Locally (Environment Variables) - RECOMMENDED
Instead of editing files, you can set environment variables in your terminal before running the app.

**Windows (PowerShell):**
```powershell
$env:MAIL_USERNAME="your-email@gmail.com"
$env:MAIL_PASSWORD="your-16-char-app-password"
mvn spring-boot:run
```

**Linux/Mac:**
```bash
export MAIL_USERNAME="your-email@gmail.com"
export MAIL_PASSWORD="your-16-char-app-password"
mvn spring-boot:run
```

### Option B: For Cloud Deployment (Render.com)
1.  Go to your Render Dashboard -> **Environment**.
2.  Add a new Environment Variable:
    *   **Key:** `MAIL_USERNAME`
    *   **Value:** `your-email@gmail.com`
3.  Add another Environment Variable:
    *   **Key:** `MAIL_PASSWORD`
    *   **Value:** `your-16-char-app-password` (remove spaces)

### Option C: Editing `application.properties` (Not Recommended for Git)
*Only do this if you are testing locally and NOT pushing to GitHub.*

Open `src/main/resources/application.properties` and update:
```properties
spring.mail.username=your-email@gmail.com
spring.mail.password=your-16-char-app-password
```

## Troubleshooting
*   **"Authentication Failed"**: Ensure you copied the App Password correctly without extra spaces.
*   **"File too large"**: SafeShare will automatically skip attaching files larger than 25MB (Gmail's limit) and will send the download code instead.
