#!/usr/bin/env bash
set -euo pipefail

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/android-sdk}}"
SDK_PACKAGES=()
[ -d "$SDK_DIR/platforms/android-37.0" ] || SDK_PACKAGES+=("platforms;android-37.0")
[ -d "$SDK_DIR/build-tools/37.0.0" ] || SDK_PACKAGES+=("build-tools;37.0.0")
[ -d "$SDK_DIR/build-tools/36.0.0" ] || SDK_PACKAGES+=("build-tools;36.0.0")

if [ "${#SDK_PACKAGES[@]}" -gt 0 ] && command -v sdkmanager >/dev/null 2>&1; then
  yes | sdkmanager --licenses >/dev/null 2>&1 || true
  sdkmanager --install "${SDK_PACKAGES[@]}"
fi

if [ ! -f local.properties ] && [ -d "$SDK_DIR" ]; then
  printf "sdk.dir=%s\n" "$SDK_DIR" > local.properties
fi

if [ ! -f debug.keystore ]; then
  keytool -genkeypair -v \
    -keystore debug.keystore \
    -storepass android \
    -alias androiddebugkey \
    -keypass android \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi

# Work around HTTP 429 rate limits on Maven Central from shared cloud egress IPs
# without modifying project Gradle files.
if [ ! -f "$HOME/.gradle/init.gradle" ] && command -v curl >/dev/null 2>&1; then
  status=$(curl -s -o /dev/null -w "%{http_code}" https://repo.maven.apache.org/maven2/ || true)
  if [ "$status" = "429" ]; then
    mkdir -p "$HOME/.gradle"
    cat > "$HOME/.gradle/init.gradle" <<'EOF'
def mirrorUrl = "https://maven-central.storage-download.googleapis.com/maven2/"

def rewriteRepos = { repos ->
    repos.withType(MavenArtifactRepository).all { repo ->
        def url = repo.url.toString()
        if (url.startsWith("https://repo.maven.apache.org/maven2") ||
            url.startsWith("https://repo1.maven.org/maven2")) {
            repo.url = mirrorUrl
        }
    }
}

beforeSettings { settings ->
    rewriteRepos(settings.pluginManagement.repositories)
    rewriteRepos(settings.dependencyResolutionManagement.repositories)
}

allprojects { project ->
    rewriteRepos(project.buildscript.repositories)
    rewriteRepos(project.repositories)
    project.tasks.withType(Test).configureEach {
        systemProperty "robolectric.dependency.repo.url", mirrorUrl
    }
}
EOF
  fi
fi

./gradlew assembleDebug testDebugUnitTest --no-daemon
