# Imagen única de Perfumes Loly: app Angular + API Spring Boot en un solo contenedor.
# Se usa igual en el hosting gratuito (Render) y, más adelante, en el VPS de Hostinger.
# Construir:  docker build -t perfumesloly .
# Correr:     ver docs/tecnico/despliegue.md (todas las credenciales llegan por variables de entorno).

# 1) Compilar el frontend (Angular) a archivos estáticos.
FROM node:22-alpine AS frontend
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2) Compilar el backend y meter el frontend dentro del .jar (carpeta static/).
FROM eclipse-temurin:21-jdk-alpine AS backend
WORKDIR /app
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY backend/src src
COPY --from=frontend /app/dist/frontend/browser src/main/resources/static
# Las pruebas ya corren en CI; aquí solo se empaqueta.
RUN ./mvnw -B -q package -DskipTests

# 3) Imagen final: solo el JRE y el .jar, con un usuario sin privilegios.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S loly && adduser -S loly -G loly
COPY --from=backend /app/target/*.jar app.jar
USER loly
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
