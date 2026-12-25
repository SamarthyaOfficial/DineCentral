# Troubleshooting

## Docker Desktop will not start after the computer's disk filled up

**What happened:** Docker keeps everything (images, volumes such as the databases) in one big disk file. If the computer's disk fills up while Docker is writing, that file can be left mid-write. On the next start Docker shows an "unexpected error ... needs to close" window with the choices **Quit** and **Reset to factory defaults**, and its log (`%LOCALAPPDATA%\Docker\log\host\com.docker.backend.exe.log`) says:

```
preparing block device /dev/sde: formatting disk: running mkfs: exit status 1
```

**Do not click "Reset to factory defaults".** It deletes all images and volumes, including every project's database. The data is normally fine; only an unfinished journal needs replaying (we checked: the filesystem was marked "clean" and repair lost nothing).

**Fix:** free a few GB of disk space, then right-click `scripts/repair-docker-disk.ps1` > *Run with PowerShell* and accept the Windows prompt. It quits Docker, attaches the data disk to WSL, runs a read-only check and then the safe repair (`e2fsck -p`), detaches, and starts Docker again. Nothing is deleted. (It needs administrator rights and a Linux distro such as Ubuntu in WSL.) Afterwards `docker ps -a` should list your containers.

**Prevent it:** keep at least 10 GB free on the system drive. Each backend rebuild adds image layers inside Docker's disk file, and the file does not shrink by itself. `docker builder prune -f` and `docker image prune -f` clear build cache and unused images (they never touch volumes).

## The website shows 502 errors
The dev server (Vite) answers 502 when it cannot reach the backend: the backend container is stopped, still starting (embedding the dishes takes a few seconds), or Docker is down. Run `docker compose up -d`, wait for `http://localhost:8081/actuator/health` to say `UP`, and reload. The port is `BACKEND_PORT` in `.env`.

## The page is blank (white screen)
Open the browser console (F12). On Windows, Vite can occasionally cache a file as empty if it was read while being written. Stop and restart `npm run dev`.

## Tests fail on Windows with "DLL initialization routine failed"
Windows 11 ships its own `onnxruntime.dll`; newer copies clash with it. The project pins ONNX Runtime 1.17.x for this reason (see decision 0011). If you upgrade the embedding library, test on Windows.
