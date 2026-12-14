/* ((1.0) Desktop) ZombieCitySandbox.exe: starts the game with the Java that comes with it (runtime\), no install. */
#include <windows.h>
#include <wchar.h>

int WINAPI wWinMain(HINSTANCE h, HINSTANCE prev, PWSTR args, int show) {
    wchar_t dir[MAX_PATH], java[MAX_PATH + 64], jar[MAX_PATH + 64];
    static wchar_t cmd[8192];
    DWORD n = GetModuleFileNameW(NULL, dir, MAX_PATH);
    if (n == 0 || n >= MAX_PATH) return 1;
    wchar_t *slash = wcsrchr(dir, L'\\');
    if (slash) *slash = 0;
    swprintf(java, MAX_PATH + 64, L"%ls\\runtime\\bin\\javaw.exe", dir);
    swprintf(jar, MAX_PATH + 64, L"%ls\\app\\ZombieCitySandbox.jar", dir);
    if (GetFileAttributesW(java) == INVALID_FILE_ATTRIBUTES || GetFileAttributesW(jar) == INVALID_FILE_ATTRIBUTES) {
        MessageBoxW(NULL, L"The game's files are missing. Keep ZombieCitySandbox.exe in its folder, next to the "
                    L"'runtime' and 'app' folders it came with.", L"Zombie City Sandbox", MB_ICONERROR);
        return 1;
    }
    swprintf(cmd, 8192, L"\"%ls\" -XX:MaxRAMPercentage=60 -Dsun.java2d.uiScale=1 -Dsun.java2d.dpiaware=true "
             L"-jar \"%ls\" %ls", java, jar, args ? args : L"");
    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof si);
    si.cb = sizeof si;
    ZeroMemory(&pi, sizeof pi);
    if (!CreateProcessW(NULL, cmd, NULL, NULL, FALSE, 0, NULL, dir, &si, &pi)) {
        MessageBoxW(NULL, L"Couldn't start the game.", L"Zombie City Sandbox", MB_ICONERROR);
        return 1;
    }
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return 0;
}
