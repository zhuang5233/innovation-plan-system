#!/usr/bin/env python3
"""创建 GitHub Actions 部署到 Zeabur"""
from pathlib import Path

gh_workflow = Path(".github/workflows/deploy.yml")
gh_workflow.parent.mkdir(parents=True, exist_ok=True)

content = """name: Deploy to Zeabur

on:
  push:
    branches: [main]

jobs:
  deploy:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Build with Maven
        run: mvn clean package -DskipTests

      - name: Deploy to Zeabur
        uses: amondnet/zeabur-action@v2
        with:
          token: ${{ secrets.ZEABUR_TOKEN }}
          service: ${{ vars.ZEABUR_SERVICE_ID }}
"""

gh_workflow.write_text(content, encoding="utf-8")

readme_addition = """
## Zeabur 部署

1.  Fork 本仓库到你的 GitHub
2.  在 Zeabur 控制台创建项目，选择 GitHub 集成
3.  在 GitHub 仓库 Settings → Secrets 中添加 `ZEABUR_TOKEN`
4.  在 Settings → Variables 中添加 `ZEABUR_SERVICE_ID`
5.  推送代码到 main 分支即可自动部署
"""

readme = Path("README.md")
if readme.exists():
    existing = readme.read_text(encoding="utf-8")
    readme.write_text(existing + readme_addition, encoding="utf-8")
else:
    readme.write_text(readme_addition.strip(), encoding="utf-8")

print("OK - GitHub Actions workflow created")
