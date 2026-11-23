@REM ----------------------------------------------------------------------------
@REM Maven Wrapper startup batch script, version 3.3.2
@REM
@REM Uso desde la raiz del proyecto (en cmd.exe o desde tu IDE):
@REM   mvnw.cmd compile          -> Compilar
@REM   mvnw.cmd package          -> Generar JAR ejecutable
@REM   mvnw.cmd clean package    -> Limpiar y empaquetar
@REM   mvnw.cmd exec:java -Dexec.mainClass=com.dbcomponent.App -> Ejecutar
@REM ----------------------------------------------------------------------------
@SETLOCAL
@SET BASE_DIR=%~dp0
@SET WRAPPER_JAR=%BASE_DIR%.mvn\wrapper\maven-wrapper.jar
@SET WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain
@java -Xms64m -Xmx128m -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%BASE_DIR%" %WRAPPER_LAUNCHER% %*
@ENDLOCAL
