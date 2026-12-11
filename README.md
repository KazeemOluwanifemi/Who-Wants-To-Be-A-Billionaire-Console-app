# Who Wants to Be a Millionaire?

A browser-playable version of the Java quiz game. The Spring Boot app serves the game UI and API from one deployable service. The original console sources remain in `src/`.

## Run locally

Requires Java 17 and Maven.

```sh
mvn spring-boot:run
```

Open <http://localhost:8080>.

To build and run the executable JAR:

```sh
mvn package
java -jar target/millionaire-1.0.0.jar
```

## Deploy on Render

1. Sign in to Render and choose **New → Blueprint**.
2. Connect this public GitHub repository.
3. Render reads `render.yaml`, builds the Docker image, and deploys the web service.
4. Open the generated `onrender.com` URL.

The app listens on Render's `PORT` environment variable and exposes `/api/health` for health checks. You can also deploy the included `Dockerfile` on another Docker-capable host.

## Notes

Game sessions are held in memory and disappear when the service restarts. This first web version does not persist scores or provide a shared leaderboard.
