# Image de BeatFlow : construit Angular + Spring Boot (psm.jar), puis l'exécute.
# Utilisée par Railway (détectée automatiquement à la racine du dépôt) ou en local :
#   docker build -t beatflow .
#   docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=... beatflow

# ---- 1) Build : JDK 21 + Maven (via mvnw) ; le profil prod télécharge Node 18 et construit Angular
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY backend/psm backend/psm
COPY frontend frontend
WORKDIR /src/backend/psm
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw \
 && ./mvnw -B -q clean package -Pprod -DskipTests

# ---- 2) Exécution : uniquement le JRE et le jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/backend/psm/target/psm.jar psm.jar

# Fichiers audio du portail client : monter un volume Railway sur /app/uploads
ENV APP_UPLOADS_DIR=/app/uploads
# Railway indique le port via la variable PORT (server.port=${PORT:8080})
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "psm.jar"]
