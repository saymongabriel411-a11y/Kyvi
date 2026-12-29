# Kyvi: arquitetura e etapas

## Situação atual (0.4)
- Java, um módulo `app`, sem testes automatizados.
- APK de depuração pelo GitHub Actions. Ainda não validado em aparelho.
- Existe: lista de jogos, painel flutuante, teclas para toque, analógico WASD, perfis por jogo, cores, controles de mídia.

## Arquitetura alvo (Kotlin)
- `core`: modelos de perfil, validação e conflitos (sem Android, com testes unitários).
- `data`: persistência, migração dos perfis atuais, backup, importação e exportação.
- `input`: detecção e testadores de teclado, mouse e gamepad.
- `mapping`: execução dos toques (acessibilidade; Shizuku em etapa própria).
- `ui`: telas, editor visual, temas e idiomas.

## Etapas (capítulos da especificação)
1. Base: Kotlin, módulos, testes no Actions (2, 58, 92-94, 79).
2. Perfis e editor: redimensionar, transparência, duplicar, conflitos (7, 9, 10, 14, 18, 61-66).
3. Dispositivos e testadores (5, 6, 21-27).
4. Telas, menu, temas, ajuda e idiomas (3, 4, 32-34, 47-50).
5. Shizuku: mouse, câmera e sensibilidade (8, 11, 12).
6. Logs, diagnóstico, estabilidade e APK assinado (44, 45, 74-78, 95, 100).
7. Demais capítulos (extras, contas, sincronização, premium), se confirmados.

## Limitações
- Acessibilidade só injeta gestos; não move a mira com o mouse.
- DPI físico do mouse não pode ser alterado pelo app.
- Compatibilidade varia por jogo e aparelho. Jogos podem punir mapeadores.
- Sem contornar proteções de jogos.

## Regra
Um capítulo só conta como concluído depois de implementado e testado.
