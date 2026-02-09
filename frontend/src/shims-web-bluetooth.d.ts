type BluetoothServiceUUID = number | string;
interface BluetoothLEScanFilter {
  services?: BluetoothServiceUUID[];
  name?: string;
  namePrefix?: string;
}
type BluetoothRemoteGATTServer = object;
interface BluetoothDevice {
  gatt?: BluetoothRemoteGATTServer;
}
