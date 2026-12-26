@echo off
cd /d "%~dp0"
if not exist build.gradle (
  echo Put this file in your ytcraft folder, next to BUILD-ME.bat, then run it again.
  pause
  exit /b 1
)
set "GIT=git"
where git >nul 2>nul && goto havegit
set "GIT=%ProgramFiles%\Git\cmd\git.exe"
if exist "%GIT%" goto havegit
echo Installing Git...
winget install --id Git.Git -e --accept-source-agreements --accept-package-agreements
if not exist "%GIT%" goto fail
:havegit
(
  echo /jdk/
  echo /jdk.zip
  echo /build/
  echo /.gradle/
  echo /PUT-IN-MODS/
  echo /ytcraft-1.0.0.jar
) > .gitignore
if not exist .git "%GIT%" init -q || goto fail
"%GIT%" config user.name "bluedogssyt-code"
"%GIT%" config user.email "bluedogssyt-code@users.noreply.github.com"
"%GIT%" remote remove origin >nul 2>nul
"%GIT%" remote add origin https://github.com/bluedogssyt-code/Youtube-Minecraft.git || goto fail
"%GIT%" fetch -q origin || goto fail
"%GIT%" rev-parse --verify -q origin/main >nul && "%GIT%" reset -q origin/main
"%GIT%" add -A || goto fail
"%GIT%" diff --cached --quiet || "%GIT%" commit -q -m "Update mod" || goto fail
"%GIT%" branch -M main
echo Uploading. If a sign-in window opens, log in to GitHub there.
"%GIT%" push -u origin main || goto fail
echo DONE! Open the Actions tab on your GitHub page to get the jar.
start https://github.com/bluedogssyt-code/Youtube-Minecraft/actions
pause
exit /b 0
:fail
echo UPLOAD FAILED. Copy the error above and send it to Claude.
pause
exit /b 1
