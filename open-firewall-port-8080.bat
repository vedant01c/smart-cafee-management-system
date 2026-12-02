@echo off
echo ============================================
echo  Cafe Management - Open Port 8080 Firewall
echo ============================================
echo.
echo Adding Windows Firewall rule for port 8080...
echo (This allows your mobile phone to connect)
echo.

netsh advfirewall firewall delete rule name="Cafe Management 8080" >nul 2>&1
netsh advfirewall firewall add rule name="Cafe Management 8080" dir=in action=allow protocol=TCP localport=8080

if %errorlevel%==0 (
    echo.
    echo [SUCCESS] Port 8080 is now open!
    echo Your mobile phone can now access the cafe system.
    echo.
    echo Scan any QR code from the Admin panel:
    echo http://192.168.1.4:8080/r/cafe-central/admin
    echo.
) else (
    echo.
    echo [ERROR] Could not add rule. Make sure you right-clicked
    echo         this file and selected "Run as administrator"
    echo.
)

pause
