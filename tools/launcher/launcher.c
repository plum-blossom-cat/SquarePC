/*
 * Square.exe: starts Square for Windows.
 *
 * The app is Kotlin on the JVM. This starts it on the Java runtime shipped
 * beside this file (runtime\), with the jars in lib\ in the order the build
 * wrote to square.args, and the Spotify engine in app-resources\. Which
 * runtime, in order:
 *   1. runtime\ beside this file (the folder as built: needs nothing installed);
 *   2. the folder named by the SQUARE_JAVA environment variable (a JDK home);
 *   3. the JetBrains runtime that comes with Android Studio.
 * A JetBrains runtime is what draws the window's own title bar; any other Java
 * 17+ still runs the app, with Windows' usual title bar.
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <shlobj.h>
#include <wchar.h>

#define MAIN_CLASS L"dev.lelonio.square.desktop.MainKt"
#define JVM_ARGS L"-Xss8m -XX:+UseSerialGC -Xmx512m --add-opens=java.desktop/java.awt=ALL-UNNAMED"

static int exists(const wchar_t *path) {
    DWORD a = GetFileAttributesW(path);
    return a != INVALID_FILE_ATTRIBUTES && !(a & FILE_ATTRIBUTE_DIRECTORY);
}

/* javaw.exe under a JDK home, into out; non-zero when it is there. */
static int javaw_in(const wchar_t *home, wchar_t *out, size_t n) {
    if (!home || !*home) return 0;
    _snwprintf(out, n, L"%ls\\bin\\javaw.exe", home);
    out[n - 1] = 0;
    return exists(out);
}

/*
 * square.aot, which halves the start, is only taken by Java while the files it was
 * made from keep their dates; unzipping or copying the app changes them. They all
 * carry one date, set by tools/build_startcache.py, and here it is put back where
 * it was lost. Where that is not allowed, the app starts all the same, only slower.
 */
#define FILES_DATE 134116992000000000ULL /* 2026-01-01 00:00 UTC */

static void date_file(const wchar_t *path) {
    ULARGE_INTEGER want; want.QuadPart = FILES_DATE;
    FILETIME t = { want.LowPart, want.HighPart };
    HANDLE f = CreateFileW(path, FILE_WRITE_ATTRIBUTES, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE,
                           NULL, OPEN_EXISTING, 0, NULL);
    if (f == INVALID_HANDLE_VALUE) return;
    SetFileTime(f, NULL, NULL, &t);
    CloseHandle(f);
}

static void date_files(const wchar_t *here) {
    wchar_t path[MAX_PATH * 2];
    WIN32_FIND_DATAW d;
    ULARGE_INTEGER has;
    static const wchar_t *sets[][2] = { { L"lib", L"*.jar" }, { L"runtime\\lib", L"modules" } };
    _snwprintf(path, MAX_PATH * 2, L"%ls\\square.aot", here);
    if (!exists(path)) return;
    for (int i = 0; i < 2; i++) {
        _snwprintf(path, MAX_PATH * 2, L"%ls\\%ls\\%ls", here, sets[i][0], sets[i][1]);
        HANDLE f = FindFirstFileW(path, &d);
        if (f == INVALID_HANDLE_VALUE) continue;
        do {
            has.LowPart = d.ftLastWriteTime.dwLowDateTime; has.HighPart = d.ftLastWriteTime.dwHighDateTime;
            if (has.QuadPart == FILES_DATE) continue;
            _snwprintf(path, MAX_PATH * 2, L"%ls\\%ls\\%ls", here, sets[i][0], d.cFileName);
            date_file(path);
        } while (FindNextFileW(f, &d));
        FindClose(f);
    }
}

int WINAPI wWinMain(HINSTANCE h, HINSTANCE p, PWSTR cmd, int show) {
    (void)h; (void)p; (void)cmd; (void)show;
    wchar_t here[MAX_PATH], java[MAX_PATH * 2], home[MAX_PATH * 2], line[8192];

    GetModuleFileNameW(NULL, here, MAX_PATH);
    wchar_t *slash = wcsrchr(here, L'\\');
    if (slash) *slash = 0;

    int found = 0;
    _snwprintf(home, MAX_PATH * 2, L"%ls\\runtime", here);
    found = javaw_in(home, java, MAX_PATH * 2);
    if (!found) {
        DWORD got = GetEnvironmentVariableW(L"SQUARE_JAVA", home, MAX_PATH * 2);
        if (got > 0 && got < MAX_PATH * 2) found = javaw_in(home, java, MAX_PATH * 2);
    }
    if (!found) {
        wchar_t pf[MAX_PATH];
        if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_PROGRAM_FILES, NULL, 0, pf))) {
            _snwprintf(home, MAX_PATH * 2, L"%ls\\Android\\Android Studio\\jbr", pf);
            found = javaw_in(home, java, MAX_PATH * 2);
        }
    }
    if (!found) {
        MessageBoxW(NULL,
            L"Square's runtime folder is missing.\n\n"
            L"Keep the folders that came with Square.exe (runtime, lib and app-resources) "
            L"beside it, or set SQUARE_JAVA to a Java 17+ folder.",
            L"Square", MB_OK | MB_ICONERROR);
        return 1;
    }

    date_files(here);

    /* The class path in the build's order where it wrote one, else every jar. */
    wchar_t args[MAX_PATH * 2], classpath[MAX_PATH * 2 + 16];
    _snwprintf(args, MAX_PATH * 2, L"%ls\\square.args", here);
    args[MAX_PATH * 2 - 1] = 0;
    if (exists(args)) _snwprintf(classpath, MAX_PATH * 2 + 16, L"@square.args");
    else _snwprintf(classpath, MAX_PATH * 2 + 16, L"-cp \"%ls\\lib\\*\"", here);
    classpath[MAX_PATH * 2 + 15] = 0;

    _snwprintf(line, 8192,
        L"\"%ls\" " JVM_ARGS L" \"-Dcompose.application.resources.dir=%ls\\app-resources\" "
        L"%ls " MAIN_CLASS,
        java, here, classpath);
    line[8191] = 0;

    STARTUPINFOW si = { sizeof si };
    PROCESS_INFORMATION pi;
    if (!CreateProcessW(java, line, NULL, NULL, FALSE, 0, NULL, here, &si, &pi)) {
        wchar_t msg[512];
        _snwprintf(msg, 512, L"Square could not start Java (error %lu).", GetLastError());
        MessageBoxW(NULL, msg, L"Square", MB_OK | MB_ICONERROR);
        return 1;
    }
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return 0;
}
