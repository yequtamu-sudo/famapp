@echo off
setlocal
set DIRNAME=%%~dp0
if "%%DIRNAME%%" == "" set DIRNAME=.
set APP_BASE_NAME=%%~n0
set APP_HOME=%%DIRNAME%%
set CLASSPATH=%%APP_HOME%%\gradle\wrapper\gradle-wrapper.jar
if not "%C:\Program Files\Android\Android Studio\jbr%" == "" goto findJavaFromJavaHome
set JAVA_EXE=java.exe
%%JAVA_EXE%% -version >nul 2>&1
if %0% equ 0 goto execute
echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH. 1>&2
exit /b 1
:findJavaFromJavaHome
set JAVA_HOME=%C:\Program Files\Android\Android Studio\jbr%
set JAVA_EXE=%C:\Program Files\Android\Android Studio\jbr%\bin\java.exe
if exist "%%JAVA_EXE%%" goto execute
echo ERROR: JAVA_HOME is set to an invalid directory: %C:\Program Files\Android\Android Studio\jbr% 1>&2
exit /b 1
:execute
"%%JAVA_EXE%%" %%DEFAULT_JVM_OPTS%% %%JAVA_OPTS%% %%GRADLE_OPTS%% "-Dorg.gradle.appname=%%APP_BASE_NAME%%" -classpath "%%CLASSPATH%%" org.gradle.wrapper.GradleWrapperMain %%*
