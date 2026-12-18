@echo off
pip install minecraft-launcher-lib pyinstaller
pyinstaller --onefile --noconsole --name MyLauncher --icon icon.ico --add-data "icon.ico;." --add-data "logo.png;." launcher.py
echo.
echo Gotovo! Fail lezhit v papke dist\MyLauncher.exe
pause
