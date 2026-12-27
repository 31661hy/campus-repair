# Merge 冲突演练记录（2026-12-27）

> 仅在工作区副本的本地 git 仓库演练，不涉及真实 GitHub 仓库。
> 基线：第 4 周代码包（原仓库 main `75bda7c` 快照），本地重新初始化 git 历史。

## 一、演练场景

两个分支从同一个提交出发，同时修改演练文件的同一行，模拟「两人改了同一处」。

| 分支 | 提交 | 那一行的写法 |
|---|---|---|
| `main` | `62127e5` | 表格列宽方案：按内容自适应。 |
| `drill/feature-line` | `ae7e965` | 表格列宽方案：固定 2.5 / 9.5 / 4.0 cm。 |

## 二、冲突原文

在 `main` 上执行 `git merge --no-ff drill/feature-line`，得到：

```text
Auto-merging docs/evidence/week5/merge-conflict-drill-20261227.md
CONFLICT (content): Merge conflict in docs/evidence/week5/merge-conflict-drill-20261227.md
Automatic merge failed; fix conflicts and then commit the result.
```

冲突文件里同一行出现两段：

```text
<<<<<<< HEAD
表格列宽方案：按内容自适应。
=======
表格列宽方案：固定 2.5 / 9.5 / 4.0 cm。
>>>>>>> drill/feature-line
```

## 三、怎么解决

1. 先读冲突文件，确认两边改的是同一处、目的相同（定一种表格列宽方案），不是功能冲突；
2. 采用固定列宽方案（与第 4 周周报表格的实际宽度 2.5 / 9.5 / 4.0 cm 一致），删掉冲突标记和另一段；
3. `git add` 后提交合并；`git status` 确认工作区干净；
4. 删除已合并的演练分支 `drill/feature-line`。

## 四、结果

- 冲突已解决并产生合并提交（见同目录 `merge-conflict-drill-20261227.log` 的 git log）；
- 解决后文件保留：`表格列宽方案：固定 2.5 / 9.5 / 4.0 cm。`；
- 结论：演练了「分支并行改同一处 → merge 报冲突 → 人工合并 → 提交 → 删分支」全流程。

## 五、说明

- 这是一次**演练**，不是真实多人协作冲突；不影响真实 GitHub 仓库；
- 本地 git 历史从第 4 周快照重新初始化，不包含原仓库历史提交，周报不把它写成远程交付。
