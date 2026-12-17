; Compile depois de executar gerar.ps1
#include "target\pacote.iss"

[Setup]
AppId={{53E31CF6-B637-4260-9943-25A1EBFE44B0}
AppName=LibTeca
AppVersion=1.0.0
AppPublisher=LibTeca
DefaultDirName={localappdata}\Programs\LibTeca
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
DisableProgramGroupPage=yes
WizardStyle=modern
SetupIconFile=LibTeca.ico
UninstallDisplayIcon={app}\LibTeca.exe
OutputDir=target
OutputBaseFilename=LibTeca-Setup
Compression=lzma2/fast
SolidCompression=yes
CloseApplications=yes
RestartApplications=no

[Languages]
Name: "ptbr"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"

[Tasks]
Name: "desktopicon"; Description: "Criar atalho na área de trabalho"; GroupDescription: "Atalhos"

[Files]
Source: "{#Build}\dist\LibTeca\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{userprograms}\LibTeca"; Filename: "{app}\LibTeca.exe"; WorkingDir: "{app}"
Name: "{userdesktop}\LibTeca"; Filename: "{app}\LibTeca.exe"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\LibTeca.exe"; Description: "Abrir o LibTeca"; WorkingDir: "{app}"; Flags: nowait postinstall skipifsilent
