@echo off
cd /d "%~dp0"
for /d %%D in (jdk\jdk-25*) do if exist "%%D\bin\javac.exe" goto havejava
if not exist jdk mkdir jdk
echo Downloading Java 25...
curl -L -f -o jdk.zip "https://api.adoptium.net/v3/binary/latest/25/ga/windows/x64/jdk/hotspot/normal/eclipse" || goto fail
tar -xf jdk.zip -C jdk || goto fail
del jdk.zip
:havejava
for /d %%D in (jdk\jdk-25*) do set "JAVA_HOME=%CD%\%%D"
echo Building the mod, this takes a few minutes...
call gradlew.bat build || goto fail
copy /y build\libs\ytcraft-1.0.0.jar . >nul || goto fail
if not exist PUT-IN-MODS mkdir PUT-IN-MODS
copy /y ytcraft-1.0.0.jar PUT-IN-MODS >nul || goto fail
echo Downloading the required mods...
curl -L -f -o PUT-IN-MODS\fabric-api-0.170.0+26.4.1.jar "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.170.0+26.4.1/fabric-api-0.170.0+26.4.1.jar" || goto fail
curl -L -f -o PUT-IN-MODS\mcef-modern-0.3.4.jar "https://api.modrinth.com/maven/maven/modrinth/mcef-modern/0.3.4+mc26.4.jcef146.0.10/mcef-modern-0.3.4+mc26.4.jcef146.0.10.jar" || goto fail
echo DONE! Copy everything in the PUT-IN-MODS folder into your mods folder.
pause
exit /b 0
:fail
if exist jdk.zip (
  del jdk.zip
  rmdir /s /q jdk
)
echo BUILD FAILED. Copy the error above and send it to Claude.
echo If it says no space left or failure writing, see the list below.
call CHECK-SPACE.bat nopause
pause
exit /b 1
