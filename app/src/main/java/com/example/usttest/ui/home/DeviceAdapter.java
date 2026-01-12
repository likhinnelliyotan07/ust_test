package com.example.usttest.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.usttest.R;
import com.example.usttest.data.model.Device;
import com.example.usttest.databinding.ItemDeviceBinding;

/**
 * RecyclerView Adapter for displaying discovered devices
 */
public class DeviceAdapter extends ListAdapter<Device, DeviceAdapter.DeviceViewHolder> {
    
    private final OnDeviceClickListener listener;
    
    public interface OnDeviceClickListener {
        void onDeviceClick(Device device);
    }
    
    public DeviceAdapter(OnDeviceClickListener listener) {
        super(new DeviceDiffCallback());
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDeviceBinding binding = ItemDeviceBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new DeviceViewHolder(binding, listener);
    }
    
    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        holder.bind(getItem(position));
    }
    
    static class DeviceViewHolder extends RecyclerView.ViewHolder {
        
        private final ItemDeviceBinding binding;
        private final OnDeviceClickListener listener;
        
        DeviceViewHolder(ItemDeviceBinding binding, OnDeviceClickListener listener) {
            super(binding.getRoot());
            this.binding = binding;
            this.listener = listener;
        }
        
        void bind(Device device) {
            binding.tvDeviceName.setText(device.getName());
            binding.tvIpAddress.setText(device.getIpAddress());
            
            // Set status
            if (device.isOnline()) {
                binding.tvStatus.setText(itemView.getContext().getString(R.string.device_online));
                binding.tvStatus.setTextColor(itemView.getContext().getColor(R.color.online));
                binding.viewStatus.setBackgroundResource(R.drawable.status_online);
            } else {
                binding.tvStatus.setText(itemView.getContext().getString(R.string.device_offline));
                binding.tvStatus.setTextColor(itemView.getContext().getColor(R.color.offline));
                binding.viewStatus.setBackgroundResource(R.drawable.status_offline);
            }
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeviceClick(device);
                }
            });
        }
    }
    
    static class DeviceDiffCallback extends DiffUtil.ItemCallback<Device> {
        @Override
        public boolean areItemsTheSame(@NonNull Device oldItem, @NonNull Device newItem) {
            return oldItem.getIpAddress().equals(newItem.getIpAddress());
        }
        
        @Override
        public boolean areContentsTheSame(@NonNull Device oldItem, @NonNull Device newItem) {
            return oldItem.equals(newItem);
        }
    }
}

