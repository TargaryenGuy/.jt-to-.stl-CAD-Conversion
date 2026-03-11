import os
import struct
import time

def combine_stls_fast(folder_path):
    # 1. Gather valid files
    try:
        files = [f for f in os.listdir(folder_path) if f.lower().endswith(".stl")]
        files.sort()
    except Exception:
        return
    
    if len(files) < 2:
        return

    # 2. Setup paths
    folder_name = os.path.basename(folder_path)
    output_dir = os.path.join(folder_path, f"{folder_name}_Combined")
    os.makedirs(output_dir, exist_ok=True)
    output_file = os.path.join(output_dir, f"{folder_name}.stl")

    if os.path.exists(output_file):
        return # Skip if exists

    print(f"Processing: {folder_name} ({len(files)} files)")

    total_triangles = 0
    
    try:
        with open(output_file, 'wb') as out_f:
            # Write a placeholder header (80 bytes) and placeholder count (4 bytes)
            out_f.write(b'\0' * 80)
            out_f.write(struct.pack('<I', 0))

            for i, fname in enumerate(files):
                file_path = os.path.join(folder_path, fname)
                
                # Optional: Simple status print
                # print(f"  -> Merging {i+1}/{len(files)}: {fname}")

                with open(file_path, 'rb') as in_f:
                    # Read Header (80 bytes) + Triangle Count (4 bytes)
                    header = in_f.read(80)
                    count_bytes = in_f.read(4)
                    
                    if len(count_bytes) < 4: continue 
                    
                    # Unpack the triangle count
                    count = struct.unpack('<I', count_bytes)[0]
                    
                    # Size of triangle data = count * 50 bytes
                    data_size = count * 50
                    
                    # Stream bytes from input to output (1MB chunks)
                    copied = 0
                    while copied < data_size:
                        chunk_size = min(1024 * 1024, data_size - copied) 
                        chunk = in_f.read(chunk_size)
                        if not chunk: break
                        out_f.write(chunk)
                        copied += len(chunk)

                    total_triangles += count

            # FINAL STEP: Update the total count at the beginning of the file
            out_f.seek(80)
            out_f.write(struct.pack('<I', total_triangles))
            
    except Exception as e:
        print(f"Error processing {folder_name}: {e}")

def main():
    base_dir = os.path.dirname(os.path.abspath(__file__))
    start_time = time.time()
    
    print("\nScanning folders...\n")
    
    target_folders = []
    for root, dirs, files in os.walk(base_dir):
        # Exclude existing 'Combined' folders
        dirs[:] = [d for d in dirs if not d.endswith("_Combined")]
        
        if any(f.lower().endswith(".stl") for f in files):
            target_folders.append(root)

    if not target_folders:
        print("No folders with STL files found.")
        return

    for folder in target_folders:
        combine_stls_fast(folder)

    print(f"\nFinished in {time.time() - start_time:.1f} seconds")

if __name__ == "__main__":
    main()