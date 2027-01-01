# Imagen del backend de guardIA, en dos etapas:
#   1) "build": compila el .jar con Maven (necesita el JDK completo).
#   2) final: solo el .jar y Java para ejecutarlo (imagen más pequeña, sin compilador).
#
# Se construye desde la raíz del repositorio con `docker compose build`
# (o `docker compose up -d --build`). Los tests no se ejecutan aquí:
# se pasan aparte con `./mvnw test`.

# ---------- 1) Compilar ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

# Primero solo lo que define las dependencias: si no cambia el pom.xml,
# Docker reutiliza esta capa y no vuelve a descargar nada.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q dependency:go-offline

# Después el código, que es lo que cambia a menudo.
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -DskipTests package \
    && cp target/backend-*.jar app.jar

# ---------- 2) Ejecutar ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
