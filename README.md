# Little Oldnamed Fallback
This is an obfuscation compatibility layer that implements a fallback for old naming, as obfuscation has been removed since version 26.1.
26.1以降で難読化が解除されたため、旧命名のフォールバックを実装したobf互換レイヤーです。

It is only for mods that are based on MCPitanLib, but you can make it available for external mods with Config.
MCPitanLibを前提としているmodのみ対象ですが、Configで外部modも対象にすることができます。

## Config (config/littleoldnamedfallback.json)
```json
{
  "modsHash": "42b60aa2",
  "targetPackages": [
    "net/pitan76/ordinarycrook/",
    "net/pitan76/ygm76/"
  ],
  "enabled": true
}
```

### English
- `modsHash`: Hash value of the mod list. It changes when mods are added, removed, or updated, and is used to determine whether targetPackages needs to be updated again.
- `targetPackages`: A list of packages to be converted. Mods that are based on MCPitanLib will be automatically added.
- `enabled`: A flag to determine whether to perform name conversion. If set to false, the Little Oldnamed Fallback will not function.

### 日本語
- `modsHash`: Modリストのハッシュ値。Modの追加や削除、更新などで変わり、targetPackagesを再度更新する必要があるかどうかの判断に使用されます。
- `targetPackages`: 変換対象となるパッケージのリスト。mcpitanlibを前提とするmodは自動的に追加されます。
- `enabled`: 名前変換するかどうかのフラグ。falseにすると、Little Oldnamed Fallbackは機能しなくなります。