# simple-java-app

A tiny, dependency-free Java HTTP server (`com.sun.net.httpserver`) built to
be pushed to Git, containerized, and deployed on OpenShift.

- `GET /` → `{"message":"Hello from OpenShift!", ...}`
- `GET /health` → `{"status":"UP"}` (used as the readiness/liveness probe)

No Maven/Gradle, no framework, no external dependencies — just the JDK. This
keeps the container build fast and avoids needing network access to a
package repository during the build.

## Project layout

```
simple-java-app/
├── src/Main.java              # the app
├── Dockerfile                 # multi-stage build → small runtime image
├── openshift/openshift.yaml   # optional: declarative OpenShift resources
└── README.md
```

## 1. Push to Git

```bash
cd simple-java-app
git init
git add .
git commit -m "Initial commit: simple Java app"
git branch -M main
git remote add origin <YOUR_GIT_REPO_URL>
git push -u origin main
```

## 2. Deploy to OpenShift

You need to be logged in first:

```bash
oc login <your-cluster-url>
oc new-project simple-java-demo   # or: oc project <existing-project>
```

### Option A — Quickest: `oc new-app` from your Git repo

OpenShift will detect the `Dockerfile` and build+deploy automatically:

```bash
oc new-app --strategy=docker <YOUR_GIT_REPO_URL> --name=simple-java-app

# expose it externally with a Route
oc expose svc/simple-java-app

# watch the build
oc logs -f bc/simple-java-app

# get the route hostname
oc get route simple-java-app
```

Then:

```bash
curl http://<the-route-host-from-above>/
curl http://<the-route-host-from-above>/health
```

If your repo is private, add credentials first:
`oc create secret generic git-secret --from-literal=username=<user> --from-literal=password=<token>`
and link it: `oc set build-secret --source bc/simple-java-app git-secret`.

### Option B — Declarative: apply the YAML manifests

Edit `openshift/openshift.yaml` first:
- set `git.uri` to your repo URL
- set the Deployment's `image:` to `image-registry.openshift-image-registry.svc:5000/<YOUR_NAMESPACE>/simple-java-app:latest`

Then:

```bash
oc apply -f openshift/openshift.yaml
oc start-build simple-java-app --follow
oc get route simple-java-app
curl http://<the-route-host>/
```

### Option C — Build locally and push to a registry yourself

```bash
podman build -t quay.io/<you>/simple-java-app:latest .
podman push quay.io/<you>/simple-java-app:latest

oc new-app quay.io/<you>/simple-java-app:latest --name=simple-java-app
oc expose svc/simple-java-app
oc get route simple-java-app
```

## Notes

- The app listens on the port from the `PORT` env var (default `8080`),
  which is also what `EXPOSE`/probes in the Dockerfile and manifests use.
- The Dockerfile makes `/app` group-writable (`chgrp 0` + `g=u`) so the
  image works under OpenShift's default *restricted* SCC, which runs
  containers as an arbitrary, non-root UID in group `0`.
- To trigger automatic rebuilds on every push, add a GitHub/GitLab webhook
  pointing at the BuildConfig's webhook URL: `oc describe bc/simple-java-app`
  shows the exact URL/secret.
