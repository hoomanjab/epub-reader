# Multi-stage Dockerfile for EpubReader
# Build stage: Compile the Android project
# Runtime stage: Minimal image with built artifacts

# =============================================================================
# BASE STAGE: Android SDK + OpenJDK 17
# =============================================================================
FROM openjdk:17-slim AS base

# Install required packages
RUN apt-get update && apt-get install -y --no-install-recommends \
    wget \
    unzip \
    git \
    bash \
    curl \
    ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# Set environment variables
ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV PATH=${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/build-tools/34.0.0

# Download and install Android SDK command line tools
RUN mkdir -p ${ANDROID_HOME}/cmdline-tools && \
    wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O /tmp/cmdline-tools.zip && \
    unzip -q /tmp/cmdline-tools.zip -d ${ANDROID_HOME}/cmdline-tools && \
    mv ${ANDROID_HOME}/cmdline-tools/cmdline-tools ${ANDROID_HOME}/cmdline-tools/latest && \
    rm /tmp/cmdline-tools.zip

# Accept licenses and install SDK components
RUN yes | sdkmanager --licenses && \
    sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools" "ndk;26.1.10909125"

# Set up Gradle
ENV GRADLE_USER_HOME=/opt/gradle
ENV PATH=${PATH}:${GRADLE_USER_HOME}/bin

# =============================================================================
# BUILD STAGE: Compile the project
# =============================================================================
FROM base AS builder

WORKDIR /app

# Copy Gradle wrapper and configuration files first (for caching)
COPY gradle/ gradle/
COPY gradlew .
COPY gradlew.bat .
COPY gradle.properties .
COPY settings.gradle.kts .
COPY build.gradle.kts .

# Copy module build files
COPY app/build.gradle.kts app/build.gradle.kts
COPY core/build.gradle.kts core/build.gradle.kts
COPY reader/build.gradle.kts reader/build.gradle.kts
COPY library/build.gradle.kts library/build.gradle.kts
COPY settings/build.gradle.kts settings/build.gradle.kts
COPY data/build.gradle.kts data/build.gradle.kts
COPY ui/build.gradle.kts ui/build.gradle.kts

# Download dependencies (cached layer)
RUN chmod +x ./gradlew && ./gradlew dependencies --no-daemon || true

# Copy source code
COPY . .

# Build the project
ARG BUILD_TYPE=release
RUN ./gradlew :app:assemble${BUILD_TYPE^} --no-daemon --stacktrace

# =============================================================================
# ARTIFACT STAGE: Extract built artifacts
# =============================================================================
FROM base AS artifacts

WORKDIR /app
COPY --from=builder /app/app/build/outputs /app/outputs

# =============================================================================
# RUNTIME STAGE: Minimal image for CI/CD usage
# =============================================================================
FROM openjdk:17-slim AS runtime

# Install minimal tools for artifact handling
RUN apt-get update && apt-get install -y --no-install-recommends \
    unzip \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /artifacts

# Copy built artifacts from artifact stage
COPY --from=artifacts /app/outputs /artifacts

# Default command: list artifacts
CMD ["ls", "-la", "/artifacts"]

# =============================================================================
# DEVELOPMENT STAGE: Full development environment
# =============================================================================
FROM base AS development

WORKDIR /workspace

# Copy the entire project
COPY . .

# Grant execute permission
RUN chmod +x ./gradlew

# Default command: start bash
CMD ["/bin/bash"]