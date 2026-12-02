# i-net JFreeChart (jfreechartCC)

This is the source code of `jfreechartCC.jar`, the chart library shipped with i-net Clear Reports and other
i-net software products. It is a modified version of [JFreeChart](https://www.jfree.org/jfreechart/) 1.0.13
and is licensed under the GNU Lesser General Public License 2.1 or later (see `licence-LGPL.txt`).

The changes made by i-net software are described in `NOTICE.txt`. Each branch holds the source code as shipped
with the product version of the same name:

| Branch | Product versions |
|---|---|
| `23.10`, `24.10`, `25.10` | 23.10, 24.10, 25.10 |
| `26.4`, `26.10`, `main` | 26.4, 26.10 and the current development |

The library is built with the i-net build system. To build it yourself, compile `source/` with JCommon 1.0.24
(`org.jfree:jcommon:1.0.24`) and iText 2.1.5 (`com.lowagie:itext:2.1.5`) on the class path.

The original README of JFreeChart 1.0.13 is in `README.txt`.
