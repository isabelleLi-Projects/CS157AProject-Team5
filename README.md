# SJSU StudyFinder organized source

Technology stack
- Frontend: React 19, TypeScript, Vite, Tailwind CSS, Leaflet, and React Leaflet
- Backend: Java 17, JSP, Jakarta Servlets, Maven, and Apache Tomcat
- Database: MySQL
- Email: SMTP for SJSU email verification and reward delivery
- Architecture: Three-tier architecture

## Running the JSP/MySQL version

The study-spots page is served directly by `study-spots.jsp`. It loads data through `StudySpotService`, which calls `StudySpotDAO`; the DAO is the only layer that executes SQL. No study-spot servlet is required.

## Authentication email setup

Signup uses the JSP `login.jsp` page and sends a six-digit verification code before creating the user. Configure these environment variables in the Eclipse Tomcat server's **Arguments > Environment** tab:

```text
STUDYFINDER_SMTP_HOST=smtp.gmail.com
STUDYFINDER_SMTP_PORT=587
STUDYFINDER_SMTP_USER=your-email@gmail.com
STUDYFINDER_SMTP_PASSWORD=your-gmail-app-password
STUDYFINDER_SMTP_FROM=your-email@gmail.com
```

The SMTP account needs an app password; do not use the normal Gmail password. The database connection variables remain:

```text
STUDYFINDER_DB_URL=jdbc:mysql://127.0.0.1:3306/studyfinder?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
STUDYFINDER_DB_USER=root
STUDYFINDER_DB_PASSWORD=your_mysql_password
```

# StudyFinder Backend

## Requirements

- Java 17 or newer
- Maven
- MySQL
- Eclipse or another Java IDE

MySQL Connector/J is already included as a Maven dependency in `backend-v0.1/pom.xml`. Maven downloads it automatically when the backend is built with:

```bash
mvn clean package

## Database Setup

1. Start MySQL.

2a. From the project folder, run to create and delete tables:
The username `root` is commonly used for a local MySQL administrator account, but it may be different for each user. 
Replace `root` with your own MySQL username if necessary.

From the project root, create the database and tables:

```bash
mysql -u YOUR_MYSQL_USERNAME -p < backend-v0.1/sql/schema.sql
```

2b. From the project folder, run to insert sample data:
```bash
mysql -u YOUR_MYSQL_USERNAME -p < backend-v0.1/sql/seed_data.sql
```


## Database Configuration

Each team member must configure their own local MySQL connection.
These commands must be run in the same terminal session used to start the backend or Tomcat:

### Option 1: Configure Tomcat in Eclipse

1. Open the **Servers** view in Eclipse.
2. Right-click the Tomcat server.
3. Select **Open**.
4. Click **Open launch configuration**.
5. Select the **Environment** tab.
6. Click **New** and add the following variables:

| Variable | Value |
|---|---|
| `STUDYFINDER_DB_URL` | `jdbc:mysql://127.0.0.1:3306/studyfinder_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `STUDYFINDER_DB_USER` | `root` |
| `STUDYFINDER_DB_PASSWORD` | Your local MySQL password |

Do not include quotation marks around the values.

7. Click **Apply**.
8. Restart Tomcat.

### Option 2: Configure Variables in the Terminal

Before starting the backend or Tomcat, run these commands in your backend folder:

```bash
export STUDYFINDER_DB_URL='jdbc:mysql://127.0.0.1:3306/studyfinder?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export STUDYFINDER_DB_USER='root'
export STUDYFINDER_DB_PASSWORD='your_mysql_password'
export STUDYFINDER_SMTP_HOST='smtp.gmail.com'
export STUDYFINDER_SMTP_PORT='587'
export STUDYFINDER_SMTP_USER='your-email@gmail.com'
export STUDYFINDER_SMTP_PASSWORD='your-gmail-app-password'
export STUDYFINDER_SMTP_FROM='your-email@gmail.com'
```

Then start the backend or Tomcat from the same terminal session.

The terminal variables are temporary and must be configured again when opening a new terminal.

### Important Notes

- Replace `your_mysql_password` with your own local MySQL password.
- Do not commit real passwords or database credentials to Git.
- The database name `studyfinder` must match the database name in `sql/schema.sql` and `sql/seed_data.sql`.
- Each team member must configure their own local MySQL connection.

## Frontend dependencies

All frontend dependencies are listed in `frontend-v0.1/package.json`.

Install them with:

```bash
cd "$PROJECT_DIR/frontend-v0.1"
npm install
```

## How to run the Application:

1. Define `PROJECT_DIR` and `TOMCAT_DIR` with your own paths before using them:

Replace the example values with the locations on your own computer.

```bash
PROJECT_DIR="/path/to/CS157AProject-Team5"
TOMCAT_DIR="/path/to/apache-tomcat-11.0.25"
```

2. Build the Frontend

```bash
cd "$PROJECT_DIR/frontend-v0.1"
npm install
npm run build
```

3. Copy the frontend build files into the backend

```bash
cd "$PROJECT_DIR"
cp frontend-v0.1/dist/assets/*.js backend-v0.1/src/main/webapp/assets/
cp frontend-v0.1/dist/assets/*.css backend-v0.1/src/main/webapp/assets/
```

4. Copy uploaded photos (optional)
If you are updating an existing installation and need to preserve uploaded photos, run:

```bash
cp -R "$TOMCAT_DIR/webapps/SJSUStudyFinder/assets/"{study_spots,rewards,spot_photos} "$PROJECT_DIR/backend-v0.1/src/main/webapp/assets/"
```

5. Build and package the backend
```bash
cd "$PROJECT_DIR/backend-v0.1"
mvn clean package
```

6. Copy the WAR file to Tomcat
```bash
cp target/SJSUStudyFinder.war "$TOMCAT_DIR/webapps/"
```

7. Start Tomcat
```bash
"$TOMCAT_DIR/bin/catalina.sh" run
```

8. Open the webpage at: 
`http://localhost:8080/SJSUStudyFinder/study-spots.jsp`