<div align="center">

<img src="docs/banner.svg" alt="MiniUI" width="100%">

**Um launcher Android minimalista, rápido e cheio de personalidade.**

![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-33-3DDC84?logo=android&logoColor=white)
![Versão](https://img.shields.io/badge/vers%C3%A3o-1.2-6EE7B7)

</div>

---

## Sobre

**MiniUI** é um launcher pessoal para Android feito em Kotlin com Jetpack Compose. A ideia é simples: uma tela inicial limpa com relógio bonito, favoritos e uma gaveta de apps estilo A-Z com busca poderosa embutida — tudo personalizável, sem anúncios e sem coletar nada.

O projeto é mantido por **GustaKingGusta** e nasceu como uma alternativa enxuta aos launchers cheios de recursos que ninguém usa.

## Funcionalidades

### Tela inicial
- **Relógio personalizável** — estilos empilhado, horizontal, centralizado ou oculto; tamanho, cor, fonte e alinhamento ajustáveis, com sombra suave para legibilidade sobre qualquer papel de parede.
- **Favoritos** em grade ou pastas, com alinhamento (início/centro/fim) e tamanho de ícone configuráveis.
- **Player de mídia** contextual com capa do álbum, barra de progresso, play/pause, próxima/anterior e gesto de arrastar para trocar de faixa.
- **Assinatura opcional** na tela inicial.

### Gaveta A-Z e alfabeto
- Lista alfabética completa com cabeçalhos por letra.
- **Scrubber lateral com onda** — arraste o alfabeto para pular direto para uma letra, com efeito de onda que reage à proximidade do dedo, háptica por letra e intensidade ajustável.
- Exclusão de gesto do sistema (até 200 dp) para o arraste não virar "voltar".
- Acesso às configurações pelo rodapé da gaveta.

### Busca
- **Correspondência difusa (fuzzy)** com ranking por frequência de uso.
- **Calculadora embutida** — digite uma conta e copie o resultado.
- **Recentes** em atalhos quando o campo está vazio.
- Atalhos rápidos para **buscar na Web** e **Play Store** quando há poucos resultados.
- Layout pensado para uso com uma mão, ancorado acima do teclado.

### Personalização
- **Temas** claro/escuro/automático com cores dinâmicas (Material You) ou paleta própria.
- **Icon packs** instalados no aparelho + **ícones temáticos Material You** (camada monocromática dos apps com as cores do tema).
- Formatos de ícone: círculo, squircle ou original.
- **Fontes** customizadas para relógio e launcher.
- Papel de parede com **blur** nativo (com fallback de scrim quando o aparelho não suporta).
- Animações com física ajustável (spring suave, niágara ou elástico).
- Haptics globais, modo consciente (pausa antes de abrir apps viciantes) e apps ocultos/renomeados.
- **Backup e restauração** das configurações em JSON.

### Desempenho e compatibilidade
- Cache de ícones adaptativo ao RAM do aparelho (LRU dimensionado pela classe de memória).
- Boost de taxa de atualização sem trocar a resolução da tela (funciona de 60 Hz a 165 Hz em qualquer fabricante).
- Insets seguros para notch, punch-hole e barras de gestos.
- Release com **R8 + shrink de recursos**.

## Arquitetura

```
app/src/main/kotlin/dev/cloudly/launcher/
├── MainActivity.kt            # Activity única, janela edge-to-edge, blur e ciclo de vida
├── ui/                        # Jetpack Compose
│   ├── HomeScreen.kt          # Tela inicial + gaveta A-Z + orquestração das telas
│   ├── ClockText.kt           # Relógio, data e bateria
│   ├── AlphabetWaveScrubber.kt# Scrubber alfabético com efeito de onda
│   ├── SearchOverlay.kt       # Busca fuzzy, calculadora e atalhos
│   ├── MediaPill.kt           # Player de mídia flutuante
│   ├── SettingsScreen.kt      # Tela de configurações completa
│   ├── AppPopupCard.kt       # Popup contextual de app (long-press)
│   ├── Interactions.kt        # Modifiers de pressão/háptica
│   └── theme/                 # Tema Material 3
├── settings/                  # LauncherSettings + DataStore + backup JSON
├── data/                      # AppRepository, IconCache, IconPackManager
├── media/                     # Integração com MediaSession (player)
├── notifications/             # Listener de notificações (preview no popup)
├── search/                    # FuzzyMatcher e Calculator
├── s23/                       # Utilitários de display e gestos
├── launcher/                  # Helper para definir como launcher padrão
└── accessibility/             # Serviço de acessibilidade (lock screen)
```

As configurações são persistidas em **DataStore** (`SettingsRepository`) e espelhadas em **JSON** para backup (`SettingsBackup`), com retrocompatibilidade entre versões.

## Como compilar

Requisitos: **JDK 17** e **Android SDK 36** (o Gradle vem pelo wrapper).

```bash
# debug
./gradlew :app:assembleDebug

# release otimizado (R8 + shrink)
./gradlew :app:assembleRelease
```

O APK sai em `app/build/outputs/apk/`. A versão pronta também fica na aba **Releases**.

## Compatibilidade

- Android 13+ (`minSdk 33`), compilado para Android 16 (`compileSdk 36`).
- Pensado para qualquer fabricante: Samsung, Xiaomi, Motorola, Pixel, Oppo/Realme, Asus, etc.
- Testado principalmente em Samsung Galaxy (por isso os utilitários em `s23/`, hoje genéricos).

## Créditos

Criado e mantido por **GustaKingGusta**.

## Contribuições

O código é público para leitura e estudo, mas **não aceito alterações**: apenas o autor tem permissão de escrita no repositório. Sinta-se livre para aprender com ele, abrir issues para relatar problemas ou sugerir ideias.
