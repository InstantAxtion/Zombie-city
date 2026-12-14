; ((1.0) Desktop) The Windows installer: one setup file that puts the game (with its own Java) in the user's
; programs folder, adds Start menu and desktop shortcuts, and an uninstaller. No administrator rights needed.
Unicode true
SetCompressor /SOLID lzma
!include "MUI2.nsh"

!define NAME "Zombie City Sandbox"
!define VERSION "1.0"
!define UNINST "Software\Microsoft\Windows\CurrentVersion\Uninstall\ZombieCitySandbox"
!ifndef SRC
  !define SRC "..\..\build\windows\ZombieCitySandbox"
!endif
!ifndef OUT
  !define OUT "..\..\release\ZombieCitySandbox-Setup.exe"
!endif

Name "${NAME}"
OutFile "${OUT}"
InstallDir "$LOCALAPPDATA\Programs\ZombieCitySandbox"
InstallDirRegKey HKCU "Software\ZombieCitySandbox" "InstallDir"
RequestExecutionLevel user
VIProductVersion "1.0.0.0"
VIAddVersionKey "ProductName" "${NAME}"
VIAddVersionKey "FileDescription" "${NAME} Setup"
VIAddVersionKey "ProductVersion" "${VERSION}"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "LegalCopyright" "InstantAxtion"

!define MUI_ICON "icon.ico"
!define MUI_UNICON "icon.ico"
!define MUI_ABORTWARNING
!define MUI_FINISHPAGE_RUN "$INSTDIR\ZombieCitySandbox.exe"
!define MUI_FINISHPAGE_RUN_TEXT "Play ${NAME} now"

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"

Section "Game (required)" SecGame
  SectionIn RO
  ; A fresh copy each time: no stale files from an older version.
  RMDir /r "$INSTDIR\runtime"
  RMDir /r "$INSTDIR\app"
  SetOutPath "$INSTDIR"
  File /r "${SRC}\*.*"
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  CreateDirectory "$SMPROGRAMS\${NAME}"
  CreateShortcut "$SMPROGRAMS\${NAME}\${NAME}.lnk" "$INSTDIR\ZombieCitySandbox.exe"
  CreateShortcut "$SMPROGRAMS\${NAME}\Uninstall ${NAME}.lnk" "$INSTDIR\Uninstall.exe"
  WriteRegStr HKCU "Software\ZombieCitySandbox" "InstallDir" "$INSTDIR"
  WriteRegStr HKCU "${UNINST}" "DisplayName" "${NAME}"
  WriteRegStr HKCU "${UNINST}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKCU "${UNINST}" "Publisher" "InstantAxtion"
  WriteRegStr HKCU "${UNINST}" "DisplayIcon" "$INSTDIR\ZombieCitySandbox.exe"
  WriteRegStr HKCU "${UNINST}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINST}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegDWORD HKCU "${UNINST}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINST}" "NoRepair" 1
SectionEnd

Section "Desktop shortcut" SecDesktop
  CreateShortcut "$DESKTOP\${NAME}.lnk" "$INSTDIR\ZombieCitySandbox.exe"
SectionEnd

Section "Uninstall"
  ; Saves and settings (in %APPDATA%\ZombieCitySandbox) are kept.
  RMDir /r "$INSTDIR\runtime"
  RMDir /r "$INSTDIR\app"
  Delete "$INSTDIR\ZombieCitySandbox.exe"
  Delete "$INSTDIR\README.txt"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"
  Delete "$DESKTOP\${NAME}.lnk"
  RMDir /r "$SMPROGRAMS\${NAME}"
  DeleteRegKey HKCU "${UNINST}"
  DeleteRegKey HKCU "Software\ZombieCitySandbox"
SectionEnd
