# ==============================================================================
# STAGE 1: Build the Target Sub-Module
# ==============================================================================
FROM bellsoft/liberica-runtime-container:jdk-all-25-alpine AS builder
WORKDIR /app

# Define which sub-module to build (Passed during 'docker build')
ARG MODULE_NAME

# Copy Gradle wrapper and root configuration files
COPY gradle/ gradle/
COPY gradlew gradlew
COPY build.gradle settings.gradle ./

# Copy ALL sub-module build configurations to allow dependency resolution
COPY **/build.gradle ./ 
# (Note: If the wildcard copy flattens files, explicitly copy your module structures:
# COPY module-a/build.gradle ./module-a/
# COPY module-b/build.gradle ./module-b/ )

# Fetch dependencies upfront to maximize Docker layer caching
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon || true

# Copy all source code across the entire multi-module tree
COPY . .

# Compile ONLY the specific target sub-module jar
RUN ./gradlew :${MODULE_NAME}:bootJar --no-daemon -x test

# Move the built jar to a predictable location for the next stage
RUN mkdir -p /app/dist && cp ${MODULE_NAME}/build/libs/*.jar /app/dist/app.jar

# ==============================================================================
# STAGE 2: Run jdeps & jlink to build a Custom Runtime
# ==============================================================================
FROM bellsoft/liberica-runtime-container:jdk-all-25-alpine AS packager
WORKDIR /app

# Copy the built jar from stage 1
COPY --from=builder /app/dist/app.jar app.jar

# Unpack the bootJar to expose class files and dependencies for analysis
RUN jar -xf app.jar

# Analyze dependencies to identify strictly required JDK 25 modules
RUN jdeps \
    --ignore-missing-deps \
    --recursive \
    --multi-release 25 \
    --print-module-deps \
    --class-path "BOOT-INF/lib/*" \
    app.jar > modules.txt

# Assemble the custom, stripped-down JRE
RUN jlink \
    --add-modules $(cat modules.txt) \
    --strip-debug \
    --no-header-files \
    --no-man-pages \
    --output /custom-runtime

# ==============================================================================
# STAGE 3: Independent Final Execution Container
# ==============================================================================
FROM alpine:3.24
WORKDIR /app

# Install curl for health-checks as requested in your original setup
RUN apk add --no-cache curl

# Create a secure, non-root system user
RUN addgroup -S spring && adduser -S spring -G spring

# Copy the lightweight custom runtime and your independent module JAR
COPY --from=packager /custom-runtime /opt/java/runtime
COPY --from=builder /app/dist/app.jar app.jar

# Adjust ownership permissions
RUN chown -R spring:spring /app

# Switch to the secure user context
USER spring

# Expose the app port
EXPOSE 2001

# Execute using your custom, stripped-down Java 25 binary
ENTRYPOINT ["/opt/java/runtime/bin/java", "-jar", "app.jar"]
