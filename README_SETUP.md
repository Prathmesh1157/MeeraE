# MeeraE Developer — Eclipse, Apache Tomcat 10.1 & MySQL Setup Guide

## 1. Prerequisites
- **Java 21** (configured in Eclipse `.classpath`)
- **Apache Tomcat 10.1** (Jakarta EE 6.0 / `jakarta.servlet.*`)
- **MySQL Server 8.0+** & **MySQL Workbench**
- **MySQL Connector/J** (`mysql-connector-j-8.x.x.jar` or `9.x.x.jar`)

## 2. Database Setup (MySQL Workbench)
1. Open **MySQL Workbench** and connect to your local MySQL instance.
2. Open [`database/meerae_schema.sql`](database/meerae_schema.sql) and execute the entire script.
3. This creates the `meerae_db` database, all 10 tables (`users`, `clients`, `owners`, `projects`, `enquiries`, `agreements`, `complaints`, `complaint_images`, `documents`, `blogs`), and seeds sample luxury projects and blog articles.
4. Database credentials in `src/main/java/com/meerae/util/DBConnection.java` are configured for `localhost:3306/meerae_db`, user `root`, password `prathamesh1234` (you can also override via environment variables `MEERAE_DB_URL`, `MEERAE_DB_USER`, `MEERAE_DB_PASSWORD`).

## 3. Add MySQL JDBC Driver
1. Download `mysql-connector-j-8.x.x.jar` (Platform Independent) from https://dev.mysql.com/downloads/connector/j/
2. Copy the `.jar` file into:
   `src/main/webapp/WEB-INF/lib/`
3. In Eclipse: Right-click project **MeeraE** → **Refresh (F5)**.

## 4. Run on Apache Tomcat 10.1 in Eclipse
1. Right-click **MeeraE** → **Run As** → **Run on Server** → Select **Apache Tomcat v10.1**.
2. Open `http://localhost:8080/MeeraE/` in your browser.
3. On first startup, `AppStartupListener` automatically seeds two demo accounts (if `users` is empty):
   - **Owner / Admin**: `owner@meeraedeveloper.com` / `Owner@123`
   - **Sample Client**: `client@meeraedeveloper.com` / `Client@123`

## 5. Automatic Email Notifications (Jakarta Mail + Gmail SMTP)
1. Download the Jakarta Mail JARs compatible with Tomcat 10.1 / 11 (`jakarta.mail.*`):
   - `jakarta.mail-api-2.1.3.jar`
   - `angus-mail-2.0.3.jar`
   - `jakarta.activation-api-2.1.3.jar`
   - `angus-activation-2.0.2.jar`
   Place them inside `src/main/webapp/WEB-INF/lib/` and refresh the project in Eclipse (**F5**).
2. In your Google Account, enable **2-Step Verification** and generate a 16-character **App Password** under *Security → App passwords*.
3. Set these environment variables (in Windows System Environment Variables, or in Eclipse under **Run Configurations → Apache Tomcat → Environment**):
   - `MEERAE_SMTP_USER` = your Gmail address (e.g. `yourname@gmail.com`)
   - `MEERAE_SMTP_PASS` = your 16-character Gmail App Password
   - Optional: `MEERAE_PORTAL_URL` = `http://localhost:8080/MeeraE/login.html`
4. Run the `email_logs` table creation statement in [`database/meerae_schema.sql`](database/meerae_schema.sql) in MySQL Workbench if your database was created earlier.
