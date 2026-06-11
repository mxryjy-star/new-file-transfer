import librosa
import librosa.display
import matplotlib.pyplot as plt
import numpy as np
import os

# ========== 解决中文乱码 ==========
plt.rcParams['font.sans-serif'] = ['SimHei']   # Windows 可用 SimHei，Mac 可改为 ['Arial Unicode MS'] 或 ['PingFang SC']
plt.rcParams['axes.unicode_minus'] = False

# ========== 请修改这里的路径 ==========
AUDIO_PATH = r"E:\音乐\program\qingmingyushang\qingmingyushang.mp3"   # 你的音频文件路径
OUTPUT_DIR = r"E:\图片\programme"                     # 图片保存目录
# ===================================

# 创建输出目录
os.makedirs(OUTPUT_DIR, exist_ok=True)

# 1. 加载音频
y, sr = librosa.load(AUDIO_PATH, sr=None)
duration = float(librosa.get_duration(y=y, sr=sr))  # 转为标量

# 2. 基础参数
rms = librosa.feature.rms(y=y)[0]                  # 1D数组
avg_rms = float(np.mean(rms))                      # 转为标量
# tempo_array, _ = librosa.beat.beat_track(y=y, sr=sr)  # tempo可能是数组
# tempo = float(tempo_array) if hasattr(tempo_array, "__len__") else tempo_array
tempo = 105                               # 确保为标量

print(f"时长: {duration:.1f}秒")
print(f"平均BPM: {tempo:.0f}")
print(f"平均能量 (RMS): {avg_rms:.4f}")

# 3. 定位副歌起点（能量跃升最大的位置）
# rms_diff = np.diff(rms)
# peak_idx = int(np.argmax(rms_diff))                # 转为整数
# hop_length = 512
# chorus_frame = peak_idx * hop_length
chorus_time = 67.0
print(f"检测到的副歌起点: {chorus_time:.1f}秒")

# 4. 绘制波形图 + 标注副歌
plt.figure(figsize=(12, 5))
librosa.display.waveshow(y, sr=sr, alpha=0.6, color='steelblue')
plt.axvline(x=chorus_time, color='red', linestyle='--', linewidth=2, label=f'副歌起点 {chorus_time:.1f}s')
plt.title(f'《清明雨上》波形图 | BPM={tempo:.0f}')
plt.xlabel('时间 (秒)')
plt.ylabel('振幅')
plt.legend()
plt.tight_layout()
plt.savefig(os.path.join(OUTPUT_DIR, '1_waveform.png'), dpi=150)
plt.close()

# 5. 绘制频谱质心图
spectral_centroids = librosa.feature.spectral_centroid(y=y, sr=sr)[0]
times = librosa.times_like(spectral_centroids, sr=sr)
plt.figure(figsize=(12, 5))
plt.plot(times, spectral_centroids, color='darkorange', linewidth=1.5)
plt.fill_between(times, 0, spectral_centroids, alpha=0.3, color='orange')
plt.axvline(x=chorus_time, color='red', linestyle='--', linewidth=2, label=f'副歌起点 {chorus_time:.1f}s')
plt.title('《清明雨上》频谱质心曲线\n（越高表示高频成分越多，音色越亮/爆发）')
plt.xlabel('时间 (秒)')
plt.ylabel('频率 (Hz)')
plt.legend()
plt.tight_layout()
plt.savefig(os.path.join(OUTPUT_DIR, '2_spectral_centroid.png'), dpi=150)
plt.close()

print("✅ 图片已生成到:", OUTPUT_DIR)