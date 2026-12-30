# peach-manual

English | [中文](README.md)

Build project for the user-manual site. Markdown content and static assets live in this module, separate from repository-root `docs/`.

## Editing and running

- Content: `index.md`, `guide`, `faq`, `changelog` and `meta` in this directory.
- Static assets: `public`. The public site stays under `/manual/`.
- Navigation and theme: `.vitepress`. `base` is `/manual/`.
- Run npm run dev / build / preview from this directory; output remains `.vitepress/dist`.

The console builds a same-origin copy at `/manual/` before development and production builds. See [console integration](../peach-cloud-front/README.en-US.md#user-manual).

## Guides

[User manual](index.md), [maintenance](meta/maintenance.md), [configuration](meta/configuration.md). Keep the authentication gate, proxy and deployment paths when editing content.

Commands are provided for requested verification; they do not claim a build was run.
