import os
import csv
import numpy as np
import matplotlib.pyplot as plt

def main():
    csv_file = os.path.join(os.path.dirname(__file__), "lab-4", "benchmark_results.csv")
    if not os.path.exists(csv_file):
        csv_file = os.path.join(os.path.dirname(__file__), "benchmark_results.csv")
        
    if not os.path.exists(csv_file):
        print(f"Error: {csv_file} not found!")
        return

    print(f"Loading data from {csv_file}...")
    rows = []
    with open(csv_file, "r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for r in reader:
            rows.append({
                "Topology": r["Topology"],
                "N": int(r["N"]),
                "TargetEvents": int(r["TargetEvents"]),
                "ActualEvents": int(r["ActualEvents"]),
                "ElapsedMs": float(r["ElapsedMs"])
            })

    linear_rows = [r for r in rows if r["Topology"] == "Linear"]
    branched_rows = [r for r in rows if r["Topology"].startswith("Branched")]

    plots_dir = os.path.join(os.path.dirname(__file__), "plots")
    os.makedirs(plots_dir, exist_ok=True)

    # Styling
    plt.style.use("seaborn-v0_8-whitegrid" if "seaborn-v0_8-whitegrid" in plt.style.available else "default")
    plt.rcParams.update({
        "font.size": 11,
        "axes.titlesize": 13,
        "axes.labelsize": 12,
        "xtick.labelsize": 10,
        "ytick.labelsize": 10,
        "figure.titlesize": 14,
        "lines.linewidth": 2,
        "lines.markersize": 6
    })

    # =========================================================================
    # 1. Залежність T від кількості вузлів N (при різних E) для лінійної мережі
    # =========================================================================
    fig, ax = plt.subplots(figsize=(9, 6))
    event_values = sorted(list({r["TargetEvents"] for r in linear_rows}))
    colors = plt.cm.viridis(np.linspace(0.1, 0.9, len(event_values)))

    for idx, e in enumerate(event_values):
        sub = sorted([r for r in linear_rows if r["TargetEvents"] == e], key=lambda x: x["N"])
        ns = [r["N"] for r in sub]
        times = [r["ElapsedMs"] for r in sub]
        ax.plot(ns, times, marker='o', label=f"E = {e:,.0f} подій", color=colors[idx])

    ax.set_title("Залежність часу обчислення T від кількості вузлів N (Лінійна мережа)")
    ax.set_xlabel("Кількість вузлів (СМО) N")
    ax.set_ylabel("Час моделювання T (мс)")
    ax.legend(title="Кількість подій E")
    ax.grid(True, linestyle="--", alpha=0.6)
    fig.tight_layout()
    fig.savefig(os.path.join(plots_dir, "01_linear_time_vs_N.png"), dpi=300)
    plt.close(fig)

    # =========================================================================
    # 2. Залежність T від кількості подій E (при різних N) для лінійної мережі
    # =========================================================================
    fig, ax = plt.subplots(figsize=(9, 6))
    n_values = sorted(list({r["N"] for r in linear_rows}))
    colors_n = plt.cm.plasma(np.linspace(0.1, 0.9, len(n_values)))

    for idx, n in enumerate(n_values):
        sub = sorted([r for r in linear_rows if r["N"] == n], key=lambda x: x["TargetEvents"])
        events_k = [r["TargetEvents"] / 1000.0 for r in sub]
        times = [r["ElapsedMs"] for r in sub]
        ax.plot(events_k, times, marker='s', label=f"N = {n}", color=colors_n[idx])

    ax.set_title("Залежність часу обчислення T від кількості подій E (Лінійна мережа)")
    ax.set_xlabel("Кількість змодельованих подій E (тис. подій)")
    ax.set_ylabel("Час моделювання T (мс)")
    ax.legend(title="Кількість вузлів N")
    ax.grid(True, linestyle="--", alpha=0.6)
    fig.tight_layout()
    fig.savefig(os.path.join(plots_dir, "02_linear_time_vs_E.png"), dpi=300)
    plt.close(fig)

    # =========================================================================
    # 3. Порівняння: Лінійна vs Розгалужена мережа (для фіксованих E)
    # =========================================================================
    if branched_rows:
        fig, axes = plt.subplots(1, 2, figsize=(14, 6))

        # Підграфік 1: E = 250,000
        e_sample1 = 250_000
        lin_sub1 = sorted([r for r in linear_rows if r["TargetEvents"] == e_sample1], key=lambda x: x["N"])
        bra_sub1 = sorted([r for r in branched_rows if r["TargetEvents"] == e_sample1], key=lambda x: x["N"])

        axes[0].plot([r["N"] for r in lin_sub1], [r["ElapsedMs"] for r in lin_sub1], marker='o', color='blue', label="Лінійна мережа")
        axes[0].plot([r["N"] for r in bra_sub1], [r["ElapsedMs"] for r in bra_sub1], marker='^', color='orange', linestyle='--', label="Розгалужена мережа (k=5)")
        axes[0].set_title(f"Порівняння при E = {e_sample1:,.0f} подій")
        axes[0].set_xlabel("Кількість вузлів N")
        axes[0].set_ylabel("Час (мс)")
        axes[0].legend()
        axes[0].grid(True, linestyle="--", alpha=0.6)

        # Підграфік 2: E = 1,000,000
        e_sample2 = 1_000_000
        lin_sub2 = sorted([r for r in linear_rows if r["TargetEvents"] == e_sample2], key=lambda x: x["N"])
        bra_sub2 = sorted([r for r in branched_rows if r["TargetEvents"] == e_sample2], key=lambda x: x["N"])

        axes[1].plot([r["N"] for r in lin_sub2], [r["ElapsedMs"] for r in lin_sub2], marker='o', color='blue', label="Лінійна мережа")
        axes[1].plot([r["N"] for r in bra_sub2], [r["ElapsedMs"] for r in bra_sub2], marker='^', color='orange', linestyle='--', label="Розгалужена мережа (k=5)")
        axes[1].set_title(f"Порівняння при E = {e_sample2:,.0f} подій")
        axes[1].set_xlabel("Кількість вузлів N")
        axes[1].set_ylabel("Час (мс)")
        axes[1].legend()
        axes[1].grid(True, linestyle="--", alpha=0.6)

        fig.suptitle("Порівняння складності: Лінійна vs Розгалужена мережа", fontsize=15)
        fig.tight_layout()
        fig.savefig(os.path.join(plots_dir, "03_linear_vs_branched_comparison.png"), dpi=300)
        plt.close(fig)

    # =========================================================================
    # 4. 3D Поверхня складності T(N, E)
    # =========================================================================
    fig = plt.figure(figsize=(10, 7))
    ax = fig.add_subplot(111, projection='3d')

    ns = sorted(list({r["N"] for r in linear_rows}))
    es = sorted(list({r["TargetEvents"] for r in linear_rows}))

    matrix = np.zeros((len(ns), len(es)))
    for i, n in enumerate(ns):
        for j, e in enumerate(es):
            match = [r["ElapsedMs"] for r in linear_rows if r["N"] == n and r["TargetEvents"] == e]
            if match:
                matrix[i, j] = match[0]

    X, Y = np.meshgrid(np.array(es) / 1000.0, np.array(ns))
    surf = ax.plot_surface(X, Y, matrix, cmap='viridis', edgecolor='none', alpha=0.85)

    ax.set_title("3D Поверхня складності алгоритму імітації T(N, E)", pad=20)
    ax.set_xlabel("E (тис. подій)", labelpad=10)
    ax.set_ylabel("N (вузлів)", labelpad=10)
    ax.set_zlabel("Час T (мс)", labelpad=10)
    fig.colorbar(surf, ax=ax, shrink=0.5, aspect=10, label="Час (мс)")
    fig.tight_layout()
    fig.savefig(os.path.join(plots_dir, "04_surface_3d_complexity.png"), dpi=300)
    plt.close(fig)

    print(f"\nAll plots successfully saved to: {plots_dir}")

if __name__ == "__main__":
    main()
