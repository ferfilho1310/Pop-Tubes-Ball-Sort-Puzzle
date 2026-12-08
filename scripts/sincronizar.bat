@echo off
rem Alinha a pasta local com a main do GitHub depois de um push feito pelo Claude.
rem Seguro: nao apaga nenhuma alteracao sua. So move o ponteiro do Git; os arquivos ficam como estao.
rem Se houver commits locais que ainda nao estao no GitHub, ele nao faz nada.

cd /d "%~dp0.."

echo Buscando a main do GitHub...
git fetch origin main
if errorlevel 1 (
    echo Nao foi possivel falar com o GitHub. Nada foi alterado.
    goto fim
)

git merge-base --is-ancestor HEAD origin/main
if errorlevel 1 (
    echo Existem commits locais que nao estao no GitHub. Nada foi alterado.
    goto fim
)

git reset --quiet origin/main
echo.
echo Pronto: pasta alinhada com o GitHub.
echo Arquivos que continuam diferentes do GitHub (alteracoes suas, se houver):
git status --short

:fim
echo.
pause
