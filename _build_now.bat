@echo off
rem Voltaic compile check. Usage: _build_now.bat
rem NOTE: gradlew.bat must be invoked via an ABSOLUTE path with "call";
rem       a bare `gradlew.bat` fails even when the current directory is correct.
rem NOTE: do NOT pass --offline; it breaks NeoGradle's cacheVersionExecutableClient task.
rem NOTE: JDKs live under "C:\Program Files\Eclipse Adoptium", NOT "C:\Program Files\Java".
rem       The system JAVA_HOME already points at jdk-21.0.11.10-hotspot, so leave it alone.
cd /d "C:\Users\Bruker\Desktop\Modding 1.21\Voltaic"
call "C:\Users\Bruker\Desktop\Modding 1.21\Voltaic\gradlew.bat" compileJava --console=plain > build_a_out.txt 2> build_a_err.txt
echo EXITCODE=%ERRORLEVEL%>> build_a_out.txt