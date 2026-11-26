@REM ----------------------------------------------------------------------------
@REM Maven Wrapper startup batch script, version 3.3.2
@REM
@REM Uso desde la raiz del proyecto (en cmd.exe o desde tu IDE):
@REM   mvnw.cmd compile          -> Compilar
@REM   mvnw.cmd package          -> Generar JAR ejecutable
@REM   mvnw.cmd clean package    -> Limpiar y empaquetar
@REM ----------------------------------------------------------------------------
@ECHO OFF
SETLOCAL
SET "BASE_DIR=%~dp0"
SET "PROJECT_DIR=%BASE_DIR:~0,-1%"
SET "WRAPPER_JAR=%BASE_DIR%.mvn\wrapper\maven-wrapper.jar"
SET "WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain"
java -Xms64m -Xmx128m -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%PROJECT_DIR%" %WRAPPER_LAUNCHER% %*
ENDLOCAL
