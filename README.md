# 拍击测速 TapBPM

拍几下，算出速度（BPM）。给扒谱、写歌、调节奏用的。

## 怎么用

1. 打开 App，跟着你心里（或正在听的曲子）的速度，在中间的大圆上连拍
2. 拍够 4 下就出数，越多越稳
3. 停手 2.5 秒算一组，结果留在屏幕上；再拍就是新的一组
4. 「复制 BPM」可以直接粘到 DAW 里

## 算法

- 取相邻两拍时间差，先剔除 <220ms（>273 BPM）和 >2200ms（<27 BPM）的误触
- 以中位数为基准，剔除偏差超过 18% 的那几拍，剩下的取平均
- BPM = 60000 / 平均间隔毫秒；显示 1 位小数

界面还会标速度术语（Grave / Largo / Andante / Moderato / Allegro / Presto），
并给出半速、双倍的参考值——扒谱时遇到 2 倍速记谱很好用。

## 下载

- 最新 APK：https://github.com/Himzer240/tapbpm/releases
- 版本信息：`version.json`（App 内「检查更新」读的就是这个）
- APK 直链：`releases/tapbpm-1.0.apk`

## 源码

`TapBPM/` 下是完整可编译源码（aapt2 + javac + d8 + apksigner，无 Gradle）。
`src/com/doubao/tapbpm/`：TapActivity（界面与算法）、PadView（拍击盘）、UpdateChecker、ApkProvider。

## 说明

- 只测速度，不判断拍号
- 手抖、按得浅都会有一两拍的误差，多拍几下就回来了
