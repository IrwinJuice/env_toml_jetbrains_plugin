# TOML Environment Variable Inspection Suppressor

[![Version](https://img.shields.io/jetbrains/plugin/v/32414-toml-envvar.svg)](https://plugins.jetbrains.com/plugin/32414-toml-envvar)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/32414-toml-envvar.svg)](https://plugins.jetbrains.com/plugin/32414-toml-envvar)

__TOML Environment Variable Inspection Suppressor__ is a lightweight utility designed for
developers using extended TOML configurations that support environment variable interpolation
(such as the [env_toml](env_toml) crate or similar tooling).

```toml
db_url = ${DB_URL} # Required: Fails if not set
db_port = ${DB_PORT:8080} # Optional: Defaults to 8080
default_port = ${MISSING_PORT:8080}  # Optional: Defaults to 8080
empty_default = ${ENV_VALUE:} # Optional: Defaults to `None` for optional fields, or an empty string for other types
list = [ ${VAL1}, ${VAL2:c}, ${VAL3:d} ]
```

By default, the standard JetBrains TOML plugin flags environment variable placeholder
syntax like `${MY_VAR}` as a syntax error because it falls outside the TOML
specification. This plugin automatically suppresses those specific false-positive inspection
warnings so you can work with env-var-interpolated TOML files without noisy red squiggles.

### Features:

- Suppresses TOML parse-error inspections that originate from `${VAR}` placeholders
- Zero configuration required — install and it just works
- No impact on legitimate TOML syntax errors

## Installation

- Using the IDE built-in plugin system:

  <kbd>Settings/Preferences</kbd> > <kbd>Plugins</kbd> > <kbd>Marketplace</kbd> > <kbd>Search for "TOML EnvVar"</kbd> >
  <kbd>Install</kbd>

- Using JetBrains Marketplace:

  Go to [JetBrains Marketplace]( https://plugins.jetbrains.com/plugin/32414-toml-envvar) and install it by clicking
  the <kbd>Install to ...</kbd> button in case your IDE is running.

  You can also download the [latest release]( https://plugins.jetbrains.com/plugin/32414-toml-envvar/versions) from
  JetBrains Marketplace and install it manually using
  <kbd>Settings/Preferences</kbd> > <kbd>Plugins</kbd> > <kbd>⚙️</kbd> > <kbd>Install plugin from disk...</kbd>

- Manually:

  Download the [latest release](https://github.com/IrwinJuice/env_toml_jetbrains_plugin/releases/latest) and install it manually using
  <kbd>Settings/Preferences</kbd> > <kbd>Plugins</kbd> > <kbd>⚙️</kbd> > <kbd>Install plugin from disk...</kbd>


[env_toml]: https://docs.rs/env_toml/latest/env_toml/