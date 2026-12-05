# pages.yml

GitHub Actions workflow in `.github/workflows`. Source: [.github/workflows/pages.yml](../../../../.github/workflows/pages.yml).

## The file

Publishes the project site to GitHub Pages on every push to trunk: the landing page in docs/site at the root, and the book under docs/ with every tracked file it shows. It publishes only when the committed docs match the code, then fails unless the live site serves the pushed commit. CI's release job starts it on the release commit, since that job's push starts no workflow. Run it by hand on trunk to publish again.

Keys:

- `name` = `Pages`
- `on`
- `on.push`
- `on.workflow_dispatch`
- `permissions`
- `permissions.contents` = `read`
- `concurrency`: A newer push waits for the deploy in progress, and GitHub keeps only the newest run waiting, so the latest commit on trunk is the one that ends up live.
- `concurrency.group` = `pages`
- `concurrency.cancel-in-progress` = `false`
- `jobs`
- `jobs.build`: Every tracked file at its own path, as jwebserver serves the book from a checkout, with the landing page and its assets at the root and version.json naming the commit.
- `jobs.deploy`: Deploys the staged site, then waits until the live site serves this commit's version.json.

## Training

1. What is `pages.yml` for?
2. Which jobs does `pages.yml` run?
3. What starts `pages.yml`?

### Answers

1. Publishes the project site to GitHub Pages on every push to trunk: the landing page in docs/site at the root, and the book under docs/ with every tracked file it shows.
2. `build`, `deploy`.
3. `push`, `workflow_dispatch`.
