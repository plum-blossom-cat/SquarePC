/*
 * d3dcompiler_47.dll for Square: Windows' own, with a memory.
 *
 * Skia, which draws the app, hands every effect it uses (the glass, the blurs)
 * to Direct3D's compiler as text, at every start, on the window's own thread:
 * two seconds of the first frame, and four at the first melting menu. The same
 * text always compiles to the same code, so here it is compiled once and kept
 * in %LOCALAPPDATA%\Square\shaders.
 *
 * Loaded by the app before Skia (see Warm.kt): Windows then gives Skia this one
 * where it asks for d3dcompiler_47.dll by name. Everything but D3DCompile goes
 * straight to the real one in System32, and so does D3DCompile whenever anything
 * about the cache is not as expected.
 *
 * JNI_OnLoad also makes the Direct3D device on a thread of its own: Windows
 * keeps one per graphics card, so the window's own request finds it ready.
 */
#define COBJMACROS
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <bcrypt.h>
#include <d3dcommon.h>
#include <d3d12.h>
#include <dxgi1_4.h>
#include <stdio.h>
#include <wchar.h>

typedef HRESULT(WINAPI *CompileFn)(LPCVOID, SIZE_T, LPCSTR, const D3D_SHADER_MACRO *, ID3DInclude *, LPCSTR, LPCSTR,
                                   UINT, UINT, ID3DBlob **, ID3DBlob **);
typedef HRESULT(WINAPI *BlobFn)(SIZE_T, ID3DBlob **);

static INIT_ONCE once = INIT_ONCE_STATIC_INIT;
static HMODULE real;
static CompileFn realCompile;
static BlobFn makeBlob;
static wchar_t folder[MAX_PATH];
static ULONGLONG compilerVersion;

static BOOL CALLBACK setUp(PINIT_ONCE o, PVOID p, PVOID *c) {
    (void)o; (void)p; (void)c;
    wchar_t path[MAX_PATH];
    UINT n = GetSystemDirectoryW(path, MAX_PATH);
    if (!n || n > MAX_PATH - 32) return TRUE;
    wcscat(path, L"\\d3dcompiler_47.dll");
    real = LoadLibraryExW(path, NULL, LOAD_WITH_ALTERED_SEARCH_PATH);
    if (!real) return TRUE;
    realCompile = (CompileFn)GetProcAddress(real, "D3DCompile");
    makeBlob = (BlobFn)GetProcAddress(real, "D3DCreateBlob");
    /* A new compiler from Windows Update starts a new set. */
    WIN32_FILE_ATTRIBUTE_DATA a;
    if (GetFileAttributesExW(path, GetFileExInfoStandard, &a))
        compilerVersion = ((ULONGLONG)a.ftLastWriteTime.dwHighDateTime << 32 | a.ftLastWriteTime.dwLowDateTime) ^ a.nFileSizeLow;
    DWORD got = GetEnvironmentVariableW(L"LOCALAPPDATA", folder, MAX_PATH);
    if (!got || got > MAX_PATH - 120) { folder[0] = 0; return TRUE; }
    static const wchar_t *parts[] = {L"\\Square", L"\\shaders"};
    for (int i = 0; i < 2; i++) { wcscat(folder, parts[i]); CreateDirectoryW(folder, NULL); }
    return TRUE;
}
static void ready(void) { InitOnceExecuteOnce(&once, setUp, NULL, NULL); }

static int sha(BCRYPT_HASH_HANDLE h, const void *p, SIZE_T n) {
    ULONGLONG len = n; /* each piece with its length, so no two calls read alike */
    return BCryptHashData(h, (PUCHAR)&len, sizeof len, 0) >= 0 && (!n || BCryptHashData(h, (PUCHAR)p, (ULONG)n, 0) >= 0);
}
static int text(BCRYPT_HASH_HANDLE h, const char *s) { return s ? sha(h, s, strlen(s)) : sha(h, "\1", 1); }

/* The file a call's answer is kept in; zero when it cannot be named. */
static int nameOf(const void *src, SIZE_T n, const D3D_SHADER_MACRO *defs, LPCSTR entry, LPCSTR target, UINT f1, UINT f2,
                  wchar_t *out) {
    BCRYPT_ALG_HANDLE alg = NULL; BCRYPT_HASH_HANDLE h = NULL; UCHAR d[32]; int ok = 0;
    if (n > 16u << 20 || BCryptOpenAlgorithmProvider(&alg, BCRYPT_SHA256_ALGORITHM, NULL, 0) < 0) return 0;
    if (BCryptCreateHash(alg, &h, NULL, 0, NULL, 0, 0) >= 0) {
        ok = sha(h, &compilerVersion, sizeof compilerVersion) && sha(h, src, n) && text(h, entry) && text(h, target) &&
             sha(h, &f1, sizeof f1) && sha(h, &f2, sizeof f2);
        for (; ok && defs && defs->Name; defs++) ok = text(h, defs->Name) && text(h, defs->Definition);
        ok = ok && BCryptFinishHash(h, d, sizeof d, 0) >= 0;
        BCryptDestroyHash(h);
    }
    BCryptCloseAlgorithmProvider(alg, 0);
    if (!ok) return 0;
    wchar_t *w = out + swprintf(out, MAX_PATH, L"%ls\\", folder);
    for (int i = 0; i < 32; i++) w += swprintf(w, 3, L"%02x", d[i]);
    wcscpy(w, L".cso");
    return 1;
}

/* What Direct3D's compiler writes: "DXBC", a checksum of the rest, a version, its whole length. */
static int whole(const UCHAR *p, DWORD n) { return n >= 32 && !memcmp(p, "DXBC", 4) && *(const DWORD *)(p + 24) == n; }

static ID3DBlob *kept(const wchar_t *file) {
    HANDLE f = CreateFileW(file, GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_DELETE, NULL, OPEN_EXISTING, 0, NULL);
    if (f == INVALID_HANDLE_VALUE) return NULL;
    ID3DBlob *b = NULL; DWORD n = GetFileSize(f, NULL), got = 0;
    if (n >= 32 && n < 16u << 20 && SUCCEEDED(makeBlob(n, &b))) {
        if (!ReadFile(f, ID3D10Blob_GetBufferPointer(b), n, &got, NULL) || got != n ||
            !whole(ID3D10Blob_GetBufferPointer(b), n)) { ID3D10Blob_Release(b); b = NULL; }
    }
    CloseHandle(f);
    return b;
}

static void keep(const wchar_t *file, ID3DBlob *b) {
    DWORD n = (DWORD)ID3D10Blob_GetBufferSize(b), put = 0; wchar_t tmp[MAX_PATH + 24];
    if (!whole(ID3D10Blob_GetBufferPointer(b), n)) return;
    /* Written aside and moved into place: a start cut short leaves no half file. */
    swprintf(tmp, MAX_PATH + 24, L"%ls.%lu", file, GetCurrentThreadId());
    HANDLE f = CreateFileW(tmp, GENERIC_WRITE, 0, NULL, CREATE_ALWAYS, 0, NULL);
    if (f == INVALID_HANDLE_VALUE) return;
    int ok = WriteFile(f, ID3D10Blob_GetBufferPointer(b), n, &put, NULL) && put == n;
    CloseHandle(f);
    if (!ok || !MoveFileExW(tmp, file, MOVEFILE_REPLACE_EXISTING)) DeleteFileW(tmp);
}

/* SQUARE_SHADER_LOG=1: each compile and what it took, to stderr. */
static void say(const char *what, LARGE_INTEGER from, SIZE_T n) {
    static int on = -1;
    if (on < 0) on = GetEnvironmentVariableW(L"SQUARE_SHADER_LOG", NULL, 0) > 0;
    if (!on) return;
    LARGE_INTEGER now, f; QueryPerformanceCounter(&now); QueryPerformanceFrequency(&f);
    fprintf(stderr, "shader %s %.1f ms, %llu characters\n", what, (now.QuadPart - from.QuadPart) * 1000.0 / f.QuadPart, (ULONGLONG)n);
    fflush(stderr);
}

__declspec(dllexport) HRESULT WINAPI D3DCompile(LPCVOID src, SIZE_T n, LPCSTR name, const D3D_SHADER_MACRO *defs,
        ID3DInclude *inc, LPCSTR entry, LPCSTR target, UINT f1, UINT f2, ID3DBlob **code, ID3DBlob **errors) {
    LARGE_INTEGER t; QueryPerformanceCounter(&t);
    ready();
    if (!realCompile) return E_FAIL;
    wchar_t file[MAX_PATH + 80];
    int can = !inc && src && code && folder[0] && makeBlob && nameOf(src, n, defs, entry, target, f1, f2, file);
    if (can) {
        ID3DBlob *b = kept(file);
        if (b) { *code = b; if (errors) *errors = NULL; say("kept", t, n); return S_OK; }
    }
    HRESULT r = realCompile(src, n, name, defs, inc, entry, target, f1, f2, code, errors);
    if (can && SUCCEEDED(r) && *code) keep(file, *code);
    say("compiled", t, n);
    return r;
}

/* The rest of the library, passed on as it is: every argument is a pointer or a whole number. */
typedef UINT_PTR(WINAPI *Any)(UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR,
                              UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR, UINT_PTR);
#define PASS(N) __declspec(dllexport) UINT_PTR WINAPI N(UINT_PTR a, UINT_PTR b, UINT_PTR c, UINT_PTR d, UINT_PTR e, \
        UINT_PTR f, UINT_PTR g, UINT_PTR h, UINT_PTR i, UINT_PTR j, UINT_PTR k, UINT_PTR l, UINT_PTR m, UINT_PTR n) { \
    ready(); Any to = real ? (Any)GetProcAddress(real, #N) : NULL; \
    return to ? to(a, b, c, d, e, f, g, h, i, j, k, l, m, n) : (UINT_PTR)(DWORD)E_NOTIMPL; }
#include "exports.h"

static DWORD WINAPI wake(LPVOID p) {
    (void)p;
    LARGE_INTEGER t; QueryPerformanceCounter(&t);
    ready();
    HMODULE dx = LoadLibraryExW(L"d3d12.dll", NULL, LOAD_LIBRARY_SEARCH_SYSTEM32);
    HMODULE gi = LoadLibraryExW(L"dxgi.dll", NULL, LOAD_LIBRARY_SEARCH_SYSTEM32);
    if (!dx || !gi) return 0;
    HRESULT(WINAPI *factory)(REFIID, void **) = (void *)GetProcAddress(gi, "CreateDXGIFactory1");
    PFN_D3D12_CREATE_DEVICE device = (PFN_D3D12_CREATE_DEVICE)GetProcAddress(dx, "D3D12CreateDevice");
    IDXGIFactory1 *f = NULL; IDXGIAdapter1 *a = NULL;
    static ID3D12Device *held; /* for the life of the app: let go, it would be made again */
    if (factory && device && SUCCEEDED(factory(&IID_IDXGIFactory1, (void **)&f))) {
        if (SUCCEEDED(IDXGIFactory1_EnumAdapters1(f, 0, &a))) {
            device((IUnknown *)a, D3D_FEATURE_LEVEL_11_0, &IID_ID3D12Device, (void **)&held);
            IDXGIAdapter1_Release(a);
        }
        IDXGIFactory1_Release(f);
    }
    say("device ready", t, 0);
    return 0;
}

__declspec(dllexport) int JNI_OnLoad(void *vm, void *reserved) {
    (void)vm; (void)reserved;
    HANDLE h = CreateThread(NULL, 0, wake, NULL, 0, NULL);
    if (h) CloseHandle(h);
    return 0x00010008; /* JNI 1.8 */
}
