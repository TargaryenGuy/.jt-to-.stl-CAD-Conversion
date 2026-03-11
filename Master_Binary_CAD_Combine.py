import os
import struct
import time

def combine_stls_fast(folder_path, global_output_dir):
    # 1. Gather valid files
    try:
        files = [f for f in os.listdir(folder_path) if f.lower().endswith(".stl")]
        # Ensure we don't try to merge files from the output directory if it's inside base_dir
        files = [f for f in files if os.path.isfile(os.path.join(folder_path, f))]
        files.sort()
    except Exception:
        return
    
    if len(files) < 1: # Changed to 1 in case a folder only has one STL you still want moved/renamed
        return

    # 2. Setup output path
    folder_name = os.path.basename(folder_path)
    # The combined file is named after the folder and saved in the global output directory
    output_file = os.path.join(global_output_dir, f"{folder_name}.stl")

    if os.path.exists(output_file):
        print(f"Skipping: {folder_name} (Already exists)")
        return 

    print(f"Processing: {folder_name} ({len(files)} files) -> {folder_name}.stl")

    total_triangles = 0
    
    try:
        with open(output_file, 'wb') as out_f:
            # Write a placeholder header (80 bytes) and placeholder count (4 bytes)
            out_f.write(b'\0' * 80)
            out_f.write(struct.pack('<I', 0))

            for fname in files:
                file_path = os.path.join(folder_path, fname)
                
                with open(file_path, 'rb') as in_f:
                    # Read Header (80 bytes) + Triangle Count (4 bytes)
                    header = in_f.read(80)
                    count_bytes = in_f.read(4)
                    
                    if len(count_bytes) < 4: continue 
                    
                    # Unpack the triangle count
                    count = struct.unpack('<I', count_bytes)[0]
                    
                    # Size of triangle data = count * 50 bytes (Standard Binary STL)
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
    # Set the base directory to where the script is located
    base_dir = os.path.dirname(os.path.abspath(__file__))
    start_time = time.time()
    
    # Create the single output folder in the parent directory
    global_output_dir = os.path.join(base_dir, "Combined_STLs_Output")
    os.makedirs(global_output_dir, exist_ok=True)
    
    print(f"\nScanning folders...\nOutput Directory: {global_output_dir}\n")
    
    target_folders = []
    for root, dirs, files in os.walk(base_dir):
        # Exclude the output folder itself to avoid infinite loops/merging its own files
        dirs[:] = [d for d in dirs if d != "Combined_STLs_Output"]
        
        # Identify folders containing STL files
        if any(f.lower().endswith(".stl") for f in files):
            target_folders.append(root)

    if not target_folders:
        print("No folders with STL files found.")
        return

    for folder in target_folders:
        combine_stls_fast(folder, global_output_dir)

    print(f"\nFinished in {time.time() - start_time:.1f} seconds")

if __name__ == "__main__":
    main()