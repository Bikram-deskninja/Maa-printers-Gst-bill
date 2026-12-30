termux-setup-storage
pkg update -y && pkg install git -y
cd ~/storage/downloads/YOUR_FOLDER_NAME
git init
git branch -M main
git add .
git commit -m "Initial upload"
git remote add origin https://github.com/Bikram-deskninja/Major-Rampage-.git
git push -u origin main
pkg upgrade -y
git --version
ls ~/storage/downloads
ls -d ~/storage/downloads/*/
cd ~/storage/shared/"AAA MAJOR RAMPAGE EXTRACT HEREw" && ls
ls -d ~/storage/shared/*RAMPAGE* ~/storage/shared/*rampage* 2>/dev/null
cd ~/storage/shared/"AAA MAJOR RAMPAGE EXTRACT HEREw Folder" && ls
cd major-madhouse && ls
git init
git branch -M main
git add .
git commit -m "Initial upload"
git remote add origin https://github.com/Bikram-deskninja/Major-Rampage-.git
git push -u origin main
git config --global --add safe.directory '/storage/emulated/0/AAA MAJOR RAMPAGE EXTRACT HEREw Folder/major-madhouse'
git branch -M main
git add .
git commit -m "Initial upload"
git remote add origin https://github.com/Bikram-deskninja/Major-Rampage-.git
git push -u origin main
git config --global user.name "Bikram-deskninja"
git config --global user.email "your-email@example.com"
git commit -m "Initial upload"
git push -u origin main
cd ~/storage/shared/"AAA MAJOR RAMPAGE EXTRACT HEREw Folder/major-madhouse"
git push -u origin main
git push https://Bikram-deskninja:YOUR_TOKEN@github.com/Bikram-deskninja/Major-Rampage-.git main
git push -u origin main
mkdir -p .github/workflows && cat << 'EOF' > .github/workflows/build.yml
name: Build Android APK

on:
  push:
    branches: [ main ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Build Debug APK
        run: ./gradlew assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: Major-Rampage-APK
          path: app/build/outputs/apk/debug/*.apk
EOF

git add .github/workflows/build.yml
git commit -m "Add GitHub Actions APK build workflow"
git push
cd ~/storage/shared/"AAA MAJOR RAMPAGE EXTRACT HEREw Folder/major-madhouse"
touch .env.example
git add -f .env.example
git commit -m "Add .env.example"
git push
cd ~/storage/shared/"AAA MAJOR RAMPAGE EXTRACT HEREw Folder/major-madhouse"
cat << 'EOF' > .github/workflows/build.yml
name: Build Android APK

on:
  push:
    branches: [ main ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Generate debug keystore
        run: |
          if [ ! -f debug.keystore ]; then
            keytool -genkey -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
          fi

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Build Debug APK
        run: ./gradlew assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: Major-Rampage-APK
          path: app/build/outputs/apk/debug/*.apk
EOF

git add .github/workflows/build.yml
git commit -m "Auto-generate debug.keystore in workflow"
git push
ls ~/storage/downloads/*.zip
cd ~
unzip ~/storage/downloads/crate-jam.zip -d ~/crate-blast
cd ~/crate-blast
ls -la
cd ~/crate-blast
git init
git add .
git commit -m "Initial build: Crate Blast 2027 with live Unity Ads"
git branch -M main
git remote add origin https://github.com/Bikram-deskninja/Crate-Blast.git
git push -u origin main
