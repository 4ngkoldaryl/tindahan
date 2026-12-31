#!/usr/bin/env bash
set -eu
jar=$(realpath "${1:?pass android-json.jar}")
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$jar:lib/core.jar" -d "$work" src/ph/tapat/pos/{Book,Vault,Catalog,Pricing,StableScan}.java tests/*.java
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.Check
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.PricingCheck
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.ReceiveCheck
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.CatalogCheck
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.CatalogHttp
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.CartCheck
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.StoreCheck
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.DishRatesTest
java -cp "$work:$jar:lib/core.jar" ph.tapat.pos.BatchCheck
